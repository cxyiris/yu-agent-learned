package com.yupi.yuaiagent.agent.strategy;

/*
* 添加循环检测和处‌理机制，防止智能体陷入无限循环
*
* A. 追踪“行为 (Tool Calls)”而非纯文本
* 判断 Agent 是否卡住，最准确的指标是看它是不是在重复做无用功。我们应该提取出它最近调用的工具名称和参数，进行比对。
*
* B. 引入滑动窗口 (Sliding Window)
* 只检测最近的 N 轮对话（比如最近 5 次交互），而不是全局搜索。
* 如果在最近的 5 步中，同一个动作重复了 3 次，就触发警报。
*
* C. 分级处理机制 (Escalation)
*   1 ：像 OpenManus 那样，在系统提示词里追加 "你刚才尝试的方法无效，请换一种思路或调用其他工具。"
*   2 ：如果追加 Prompt 后，Agent 还是死循环，说明它彻底迷失了。此时直接抛出异常
* */

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Component;

import java.awt.*;
import java.util.List;

@Component
public class AgentLoopDetector {
    private final int WINDOW_SIZE = 5;
    private final int DUPLICATE_THRESHOLD = 3;

    /*
    * 传入最近消息列表
    * */
    public boolean isStuck(List<Message> memory){
        if (memory.size() < 5) {
            return false;
        }

        Message lastMessage = memory.get(memory.size() - 1);
//       主要比较的是助手的消息
        if (!(lastMessage instanceof AssistantMessage)) return false;
        String currentSignature = extractSignature((AssistantMessage) lastMessage);
        if (currentSignature == null || currentSignature.isEmpty()) return false;
        int duplicateCount = 0;
        int startIndex = Math.max(0, memory.size() - WINDOW_SIZE);
//        循环历史消息
        for (int i = startIndex; i < memory.size() - 1; i++) {
            Message msg = memory.get(i);
            if (msg instanceof AssistantMessage) {
//                行为标签相等直接容忍范围++
                if (currentSignature.equals(extractSignature((AssistantMessage) msg))) {
                    duplicateCount++;
                }
            }
        }
        return duplicateCount>= DUPLICATE_THRESHOLD ;

    }


//    如果你直接用 equals() 去比较这两段完整的文本，它们显然是不相等的
    private String extractSignature(AssistantMessage am) {
//        提取工具调用,只要 AI 连续几次都在试图调用同一个工具且传入了一样的参数，提取出来的签名都会是类似
        if (am.hasToolCalls()) {
            return am.getToolCalls().toString();
        }
//    如果没有工具
        String text = am.getText();
        return text != null ? text.replaceAll("[\\s\\p{Punct}]", "") : "";

    }

}
