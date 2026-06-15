package com.yupi.yuaiagent.agent.model;


import lombok.Data;
import lombok.EqualsAndHashCode;

/*
*
* 把执行的步骤划分为 think和act两步
* */
@EqualsAndHashCode(callSuper = true)
@Data
public abstract class ReActAgent extends BaseAgent{

    public abstract boolean think();

    public abstract String act();

    @Override
    public String step() {
        try {
            boolean isAct = think();
            if (!isAct){
                return "思考完成 - 无需行动";
            }
            return act();
        } catch (Exception e) {
            e.printStackTrace();
            return "步骤执行失败: " + e.getMessage();
        }
    }
}
