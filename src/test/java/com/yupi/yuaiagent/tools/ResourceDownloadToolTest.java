package com.yupi.yuaiagent.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResourceDownloadToolTest {

    @Test
    void downloadResource() {
        ResourceDownloadTool resourceDownloadTool = new ResourceDownloadTool();
        String url = "https://img1.baidu.com/it/u=709199336,933046772&fm=253&fmt=auto&app=138&f=JPEG?w=800&h=1422";
        String fileName = "view.png";
        String result = resourceDownloadTool.downloadResource(url, fileName);
        assertNotNull(result);
    }
}