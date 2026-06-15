package com.yupi.yuaiagent.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class TimeTool {
    @Tool(description = "获取当前日期，返回格式为 yyyy-MM-dd")
    public String getCurrentDate() {
        return LocalDate.now().toString();
    }
    /**
     * 获取当前时间（不含日期）
     */
    @Tool(description = "获取当前时间，返回格式为 HH:mm:ss")
    public String getCurrentTime() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    /**
     * 获取当前完整的日期和时间
     */
    @Tool(description = "获取当前完整的日期和时间，返回格式为 yyyy-MM-dd HH:mm:ss")
    public String getCurrentDateTime() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    /**
     * 按指定格式返回当前日期时间
     */
    @Tool(description = "按指定的格式化字符串返回当前日期时间，例如 yyyy-MM-dd HH:mm:ss 或 MM/dd/yyyy 等")
    public String getFormattedDateTime(
            @ToolParam(description = "日期时间格式，例如 yyyy-MM-dd HH:mm:ss") String pattern) {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(pattern));
    }

    /**
     * 获取当前时间戳（毫秒）
     */
    @Tool(description = "获取当前 Unix 时间戳，单位为毫秒")
    public long getCurrentTimestamp() {
        return System.currentTimeMillis();
    }

    /**
     * 获取当前是星期几
     */
    @Tool(description = "获取当前是星期几，返回中文名称，如“星期一”")
    public String getDayOfWeek() {
        return LocalDate.now().getDayOfWeek().getDisplayName(
                java.time.format.TextStyle.FULL, java.util.Locale.CHINESE);
    }
}
