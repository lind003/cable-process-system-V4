"""
回归预测Python脚本（修复版）
修复内容：
1. 移除所有stderr调试输出
2. 增加sys.stdout.flush()
3. 增加try-except保护JSON输出
4. 使用logging模块替代print
5. 增加数据量限制
"""
import json
import sys
import math
import os
import logging
from typing import Dict, List, Any

try:
    import numpy as np
    from sklearn.ensemble import RandomForestRegressor
    from sklearn.model_selection import train_test_split
    from sklearn.metrics import mean_squared_error, mean_absolute_error, r2_score
    SKLEARN_AVAILABLE = True
except ImportError:
    SKLEARN_AVAILABLE = False

# 配置日志：只输出到文件
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(levelname)s - %(message)s',
    handlers=[
        logging.FileHandler('regression_train.log', encoding='utf-8'),
    ]
)
logger = logging.getLogger(__name__)

def load_params():
    """加载参数"""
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

def train_and_evaluate(data: Dict[str, Any]) -> Dict[str, Any]:
    """训练随机森林回归模型并评估"""
    
    if not SKLEARN_AVAILABLE:
        return {
            "status": "error",
            "message": "scikit-learn未安装，请执行: pip install scikit-learn numpy"
        }
    
    target_param = data.get("target_param", "")
    feature_names = data.get("feature_names", [])
    records = data.get("records", [])
    test_size = data.get("test_size", 0.2)
    
    if not records or not feature_names or not target_param:
        return {"status": "error", "message": "缺少必要参数"}
    
    # 【修复】更严格的数据量限制
    max_samples = 3000
    if len(records) > max_samples:
        logger.info(f"数据量过大({len(records)}条)，截取前{max_samples}条")
        records = records[:max_samples]
    
    X = []
    y = []
    
    for record in records:
        features = []
        has_all_features = True
        for feat in feature_names:
            if feat in record and record[feat] is not None:
                try:
                    features.append(float(record[feat]))
                except (ValueError, TypeError):
                    has_all_features = False
                    break
            else:
                has_all_features = False
                break
        
        if has_all_features and target_param in record:
            try:
                target_val = float(record[target_param])
                X.append(features)
                y.append(target_val)
            except (ValueError, TypeError):
                continue
    
    n_samples = len(X)
    if n_samples < 10:
        return {"status": "error", "message": f"样本数不足: {n_samples}，需要至少10个样本"}
    
    X = np.array(X)
    y = np.array(y)
    
    if n_samples >= 20:
        X_train, X_test, y_train, y_test = train_test_split(
            X, y, test_size=test_size, random_state=42
        )
    else:
        X_train, X_test, y_train, y_test = X, X, y, y
    
    n_estimators = min(100, max(10, n_samples // 2))
    rf = RandomForestRegressor(n_estimators=n_estimators, random_state=42)
    rf.fit(X_train, y_train)
    
    y_pred = rf.predict(X_test)
    
    mse = mean_squared_error(y_test, y_pred)
    rmse = math.sqrt(mse)
    mae = mean_absolute_error(y_test, y_pred)
    r2 = r2_score(y_test, y_pred)
    
    tolerance = np.std(y) * 0.1 if len(y) > 1 else 0.01
    y_pred_class = (np.abs(y_pred - y_test) <= tolerance).astype(int)
    
    tp = np.sum(y_pred_class == 1)
    fp = np.sum((y_pred_class == 0))
    
    precision = tp / (tp + fp) if (tp + fp) > 0 else 0.0
    recall = precision
    
    feature_importance = {}
    for i, feat_name in enumerate(feature_names):
        feature_importance[feat_name] = round(float(rf.feature_importances_[i]), 4)
    
    predictions = []
    for i in range(min(20, len(y_test))):
        predictions.append({
            "actual": round(float(y_test[i]), 4),
            "predicted": round(float(y_pred[i]), 4),
            "residual": round(float(y_test[i] - y_pred[i]), 4),
            "is_accurate": bool(np.abs(y_pred[i] - y_test[i]) <= tolerance)
        })
    
    return {
        "status": "ok",
        "target_param": target_param,
        "algorithm": "RandomForest",
        "train_sample_count": len(X_train),
        "test_sample_count": len(X_test),
        "r2_score": round(float(r2), 4),
        "mse": round(float(mse), 6),
        "rmse": round(float(rmse), 6),
        "mae": round(float(mae), 6),
        "precision": round(float(precision), 4),
        "recall": round(float(recall), 4),
        "tolerance": round(float(tolerance), 6),
        "feature_importance": feature_importance,
        "predictions": predictions,
        "n_estimators": n_estimators
    }

def main():
    try:
        params = load_params()
        if params is None:
            output = json.dumps({"status": "error", "message": "缺少参数"}, ensure_ascii=False)
            sys.stdout.write(output)
            sys.stdout.flush()
            return
        
        action = params.get("action", "train")
        
        if action == "check":
            if SKLEARN_AVAILABLE:
                output = json.dumps({"status": "ok", "message": "scikit-learn可用"}, ensure_ascii=False)
            else:
                output = json.dumps({"status": "error", "message": "scikit-learn未安装"}, ensure_ascii=False)
            sys.stdout.write(output)
            sys.stdout.flush()
            return
        
        if action == "train":
            result = train_and_evaluate(params)
        elif action == "predict":
            result = {"status": "warning", "message": "预测功能需要加载已训练模型"}
        else:
            result = {"status": "error", "message": f"未知操作: {action}"}
        
        sys.stdout.write(json.dumps(result, ensure_ascii=False))
        sys.stdout.flush()
        
    except Exception as e:
        import traceback
        logger.error(f"执行失败: {str(e)}\n{traceback.format_exc()}")
        error_output = json.dumps({
            "status": "error",
            "message": str(e),
            "traceback": traceback.format_exc()
        }, ensure_ascii=False)
        sys.stdout.write(error_output)
        sys.stdout.flush()

if __name__ == "__main__":
    main()