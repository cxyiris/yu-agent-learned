package com.yupi.yuaiagent.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.http.HttpUtil;
import com.yupi.yuaiagent.constant.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.io.File;

public class ResourceDownloadTool {
    @Tool(description = "Download a resource from a URL")
    public String downloadResource(@ToolParam(description = "URL of the resource to download") String url,@ToolParam(description = "Name of the file to save the downloaded resource" )String filename) {
        String fileDir = FileConstant.FILE_SAVE_DIR+"/download";
        String filePath = fileDir + "/" + filename;
        try {
            FileUtil.mkdir(fileDir);
            HttpUtil.downloadFile(url,new File(filePath));
            return "Resource downloaded successfully";
        } catch (Exception e) {
            return "Error downloading resource: " + e.getMessage();
        }
    }
}
