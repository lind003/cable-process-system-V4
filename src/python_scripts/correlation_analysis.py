"""
相关性分析Python脚本（修复版）
修复内容：
1. 移除所有stderr调试输出（避免混入stdout）
2. 增加sys.stdout.flush()确保输出完整
3. 增加try-except保护JSON输出
4. 使用logging模块替代print
5. 增加数据量限制和分批处理
"""
import json
import sys
import os
import math
import logging
from typing import Dict, List, Any

# 配置日志：只输出到文件，不输出到stdout/stderr
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(levelname)s - %(message)s',
    handlers=[
        logging.FileHandler('correlation_analysis.log', encoding='utf-8'),
    ]
)
logger = logging.getLogger(__name__)

def load_params():
    """加载参数（支持命令行参数或文件）"""
    if len(sys.argv) < 2:
        return None
    
    if sys.argv[1] == "--file" and len(sys.argv) >= 3:
        file_path = sys.argv[2]
        with open(file_path, 'r', encoding='utf-8') as f:
            return json.load(f)
    
    if sys.argv[1] == "--check":
        return {"action": "check"}
    
    try:
        return json.loads(sys.argv[1])
    except:
        if len(sys.argv) >= 2 and os.path.exists(sys.argv[1]):
            with open(sys.argv[1], 'r', encoding='utf-8') as f:
                return json.load(f)
        raise

def pearson_correlation(x: List[float], y: List[float]) -> tuple:
    """计算Pearson相关系数和p值"""
    n = len(x)
    if n == 0 or len(y) != n:
        return 0.0, 1.0
    
    paired = [(xi, yi) for xi, yi in zip(x, y) if xi is not None and yi is not None]
    n = len(paired)
    if n < 3:
        return 0.0, 1.0
    
    x_vals = [p[0] for p in paired]
    y_vals = [p[1] for p in paired]
    
    mean_x = sum(x_vals) / n
    mean_y = sum(y_vals) / n
    
    numerator = sum((xi - mean_x) * (yi - mean_y) for xi, yi in zip(x_vals, y_vals))
    denom_x = math.sqrt(sum((xi - mean_x) ** 2 for xi in x_vals))
    denom_y = math.sqrt(sum((yi - mean_y) ** 2 for yi in y_vals))
    
    if denom_x == 0 or denom_y == 0:
        return 0.0, 1.0
    
    r = numerator / (denom_x * denom_y)
    
    if n > 3 and abs(r) < 1.0:
        try:
            t_stat = r * math.sqrt((n - 2) / (1 - r * r))
            p_value = 2 * (1 - min(1.0, abs(t_stat) / math.sqrt(n)))
        except:
            p_value = 1.0
    else:
        p_value = 1.0 if abs(r) < 0.99 else 0.0
    
    return r, p_value

def interpret_correlation(coefficient: float) -> str:
    """根据相关系数解释相关强度"""
    abs_val = abs(coefficient)
    direction = "正相关" if coefficient > 0 else "负相关"
    
    if abs_val >= 0.9:
        return f"极强{direction}"
    elif abs_val >= 0.7:
        return f"强{direction}"
    elif abs_val >= 0.5:
        return f"中等{direction}"
    elif abs_val >= 0.3:
        return f"弱{direction}"
    elif abs_val >= 0.1:
        return f"极弱{direction}"
    else:
        return "无相关"

def calculate_correlation_matrix(data: Dict[str, Any]) -> Dict[str, Any]:
    """计算8x10关联分析表"""
    process_params = data.get("process_params", [])
    quality_params = data.get("quality_params", [])
    joint_data = data.get("joint_data", [])
    material_id = data.get("material_id", "ALL")
    
    logger.info(f"处理数据: 工艺参数数={len(process_params)}, 品质参数数={len(quality_params)}, 联合数据条数={len(joint_data)}")
    
    if not joint_data:
        return {"status": "error", "message": "联合数据为空"}
    
    # 【修复】更严格的数据量限制
    max_samples = 3000
    if len(joint_data) > max_samples:
        logger.info(f"数据量过大({len(joint_data)}条)，截取前{max_samples}条")
        joint_data = joint_data[:max_samples]
    
    process_names = [p["name"] for p in process_params]
    quality_names = [q["name"] for q in quality_params]
    
    results = []
    
    for p_name in process_names:
        for q_name in quality_names:
            x_vals = []
            y_vals = []
            for record in joint_data:
                if p_name in record and q_name in record:
                    try:
                        x_val = float(record[p_name])
                        y_val = float(record[q_name])
                        x_vals.append(x_val)
                        y_vals.append(y_val)
                    except (ValueError, TypeError):
                        continue
            
            corr, p_val = pearson_correlation(x_vals, y_vals)
            strength = interpret_correlation(corr)
            
            result = {
                "process_param": p_name,
                "process_param_code": next((p["code"] for p in process_params if p["name"] == p_name), ""),
                "quality_param": q_name,
                "pearson_coefficient": round(corr, 4),
                "p_value": round(p_val, 4),
                "sample_count": len(x_vals),
                "correlation_strength": strength,
                "analysis_type": material_id
            }
            results.append(result)
    
    return {
        "status": "ok",
        "material_id": material_id,
        "process_params": process_names,
        "quality_params": quality_names,
        "detailed_results": results
    }

def main():
    try:
        params = load_params()
        if params is None:
            output = json.dumps({"status": "error", "message": "缺少参数"}, ensure_ascii=False)
            sys.stdout.write(output)
            sys.stdout.flush()
            return
        
        action = params.get("action", "calculate")
        
        if action == "check":
            output = json.dumps({"status": "ok", "message": "Python环境正常"}, ensure_ascii=False)
            sys.stdout.write(output)
            sys.stdout.flush()
            return
        
        result = calculate_correlation_matrix(params)
        
        # 【修复】确保输出纯JSON，无额外信息，并flush
        json_output = json.dumps(result, ensure_ascii=False)
        sys.stdout.write(json_output)
        sys.stdout.flush()
        
    except Exception as e:
        import traceback
        logger.error(f"执行失败: {str(e)}\n{traceback.format_exc()}")
        # 【修复】即使出错也输出JSON格式
        error_output = json.dumps({
            "status": "error",
            "message": str(e),
            "traceback": traceback.format_exc()
        }, ensure_ascii=False)
        sys.stdout.write(error_output)
        sys.stdout.flush()

if __name__ == "__main__":
    main()