package com.cableprocesssystem.utils;

import com.cableprocesssystem.config.ProcessParameterConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.Set;

/**工艺参数类，提供方法访问参数配置**/
@Component
public class ParameterUtils {

    private static ProcessParameterConfig config;

    @Autowired
    private ProcessParameterConfig parameterConfig;

    @PostConstruct
    public void init(){
        ParameterUtils.config = parameterConfig;
    }

    /** 获取参数名称 */
    public static String getName(String code) {
        return config.getParamName(code);
    }

    /** 获取参数单位 */
    public static String getUnit(String code) {
        return config.getUnit(code);
    }

    /** 校验参数值 */
    public static boolean isValid(String code, BigDecimal value) {
        return config.isValidValue(code, value);
    }

    /** 获取所有参数代码 */
    public static Set<String> getAllCodes() {
        return config.getAllCodeSet();
    }

    /** 获取必需参数代码 */
    public static Set<String> getRequiredCodes() {
        return config.getRequiredCodeSet();
    }
}
