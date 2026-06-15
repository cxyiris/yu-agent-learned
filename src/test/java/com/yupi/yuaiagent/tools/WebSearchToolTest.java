package com.yupi.yuaiagent.tools;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;
/*
* 搜索网页的工具类测试
* */

@SpringBootTest
class WebSearchToolTest {


    @Value("${search-api.api-key}")
    private String apiKey;
    @Test
    void searchWeb() {
        WebSearchTool tool = new WebSearchTool(apiKey);
        String result = tool.searchWeb("程序员鱼皮编程导航 codefather.cn");
        assertNotNull(result);
    }
}
