package com.yupi.yuaiagent.agent.event;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AgentEvent {

    private String type;
    private Integer step;
    private String title;
    private String content;

    public static AgentEvent stepStart(int step) {
        return new AgentEvent("step_start", step, "开始执行", "Step " + step);
    }

    public static AgentEvent thinking(int step, String content) {
        return new AgentEvent("thinking", step, "思考过程", content);
    }

    public static AgentEvent toolCall(int step, String content) {
        return new AgentEvent("tool_call", step, "工具调用", content);
    }

    public static AgentEvent toolResult(int step, String content) {
        return new AgentEvent("tool_result", step, "工具结果", content);
    }

    public static AgentEvent finalAnswer(int step, String content) {
        return new AgentEvent("final_answer", step, "最终回答", content);
    }

    public static AgentEvent error(String content) {
        return new AgentEvent("error", null, "执行错误", content);
    }
}
