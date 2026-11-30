package com.cableprocesssystem.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Python桥接工具类（修复版）
 * 修复内容：
 * 1. 修复输出读取逻辑（添加换行符）
 * 2. 增加JSON行自动检测
 * 3. 设置Python环境变量PYTHONIOENCODING=utf-8
 * 4. 分离stdout和stderr读取
 * 5. 修复路径重复问题（去掉pb.directory）
 */
@Slf4j
@Component
public class PythonBridgeUtil {

    @Value("${python.path:python3}")
    private String pythonPath;

    @Value("${python.script.dir:./python_scripts}")
    private String scriptDir;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 执行Python脚本并返回JSON结果（修复版）
     */
    public JsonNode executePythonScript(String scriptName, Map<String, Object> params) {
        Path tempFile = null;
        Process process = null;

        try {
            // 1. 将参数写入临时文件
            tempFile = Files.createTempFile("python_params_", ".json");
            String jsonParams = objectMapper.writeValueAsString(params);
            Files.writeString(tempFile, jsonParams, StandardCharsets.UTF_8);

            log.info("参数已写入临时文件: {}, 大小: {} bytes", tempFile, jsonParams.length());

            // 2. 构建命令 —— 使用绝对路径或相对路径，不设置工作目录
            // 【修复】scriptDir 已经是 ./python_scripts，直接拼接即可
            String scriptPath = scriptDir + "/" + scriptName;

            List<String> command = new ArrayList<>();
            command.add(pythonPath);
            command.add(scriptPath);
            command.add("--file");
            command.add(tempFile.toString());

            ProcessBuilder pb = new ProcessBuilder(command);

            // 【修复】设置Python环境变量，确保UTF-8编码
            Map<String, String> env = pb.environment();
            env.put("PYTHONIOENCODING", "utf-8");

            // 【修复】不合并错误流，单独处理错误输出
            pb.redirectErrorStream(false);

            // 【修复】不设置工作目录，使用完整路径
            // pb.directory(new File(scriptDir));  // 删除这行！

            log.info("执行Python脚本: {} {}", pythonPath, scriptPath);
            process = pb.start();

            // 3. 【修复】读取标准输出，保留换行符
            StringBuilder stdoutBuilder = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    stdoutBuilder.append(line).append("\n");
                }
            }

            // 读取错误输出
            StringBuilder stderrBuilder = new StringBuilder();
            try (BufferedReader errorReader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = errorReader.readLine()) != null) {
                    stderrBuilder.append(line).append("\n");
                }
            }

            // 4. 等待进程完成
            boolean finished = process.waitFor(300, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new RuntimeException("Python脚本执行超时(300秒): " + scriptName);
            }

            int exitCode = process.exitValue();
            String stdout = stdoutBuilder.toString().trim();
            String stderr = stderrBuilder.toString().trim();

            // 5. 检查退出码
            if (exitCode != 0) {
                log.error("Python脚本执行失败，退出码: {}, stderr: {}", exitCode, stderr);
                throw new RuntimeException(
                        String.format("Python脚本执行失败: %s, 退出码: %d, 错误: %s",
                                scriptName, exitCode, stderr));
            }

            // 6. 【修复】智能JSON检测
            JsonNode result = findAndParseJson(stdout);
            if (result == null) {
                log.error("无法从Python输出中解析JSON，stdout: {}", stdout);
                throw new RuntimeException("Python输出不包含有效的JSON");
            }

            log.info("Python脚本执行成功: {}", scriptName);
            return result;

        } catch (Exception e) {
            log.error("调用Python脚本失败: {}", scriptName, e);
            throw new RuntimeException("Python桥接调用失败: " + e.getMessage(), e);
        } finally {
            // 7. 清理资源
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    log.warn("删除临时文件失败: {}", tempFile, e);
                }
            }
        }
    }

    /**
     * 智能JSON检测：从多行输出中找到有效的JSON
     */
    private JsonNode findAndParseJson(String output) {
        if (output == null || output.isEmpty()) {
            return null;
        }

        String[] lines = output.split("\n");

        // 策略1: 尝试最后一行
        if (lines.length > 0) {
            String lastLine = lines[lines.length - 1].trim();
            if (!lastLine.isEmpty()) {
                try {
                    return objectMapper.readTree(lastLine);
                } catch (Exception e) {
                    log.debug("最后一行不是有效JSON");
                }
            }
        }

        // 策略2: 从后向前遍历，找第一个看起来像JSON的行
        for (int i = lines.length - 1; i >= 0; i--) {
            String line = lines[i].trim();
            if (line.startsWith("{") || line.startsWith("[")) {
                try {
                    return objectMapper.readTree(line);
                } catch (Exception e) {
                    // 继续尝试上一行
                }
            }
        }

        // 策略3: 尝试整个输出
        try {
            return objectMapper.readTree(output);
        } catch (Exception e) {
            log.debug("整个输出也不是有效JSON");
        }

        return null;
    }

    /**
     * 检查Python环境
     */
    public boolean checkPythonEnvironment() {
        try {
            List<String> command = Arrays.asList(pythonPath, "--version");
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.environment().put("PYTHONIOENCODING", "utf-8");
            Process process = pb.start();

            boolean finished = process.waitFor(30, TimeUnit.SECONDS);
            if (finished && process.exitValue() == 0) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                    String version = reader.readLine();
                    log.info("Python环境检测成功: {}", version);
                }
                return true;
            }
        } catch (Exception e) {
            log.error("Python环境检测失败", e);
        }
        return false;
    }
}