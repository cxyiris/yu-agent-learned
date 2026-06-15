package com.yupi.yuaiagent.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IORuntimeException;
import com.yupi.yuaiagent.constant.FileConstant;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/*
* 文件操作工具类
*
*
* */
public class FileOperationTool {

    private final String FILE_DIR = FileConstant.FILE_SAVE_DIR+"/file";

    @Tool(description = "读取指定文件名的文件")
    public String readFile(@ToolParam(description = "文件名") String filename){
        String filePath = FILE_DIR+"/"+filename;
        try {
            return FileUtil.readUtf8String(filePath);
        } catch (Exception e) {
            return "读取文件失败"+ e.getMessage();
        }

    }

    public String writeFile(@ToolParam(description = "文件名") String filename, @ToolParam(description = "文件内容") String content){
        String filePath = FILE_DIR+"/"+filename;
        try {
            FileUtil.mkdir(FILE_DIR);
            FileUtil.writeUtf8String(content, filePath);
            return "写入文件成功";
        } catch (Exception e) {
            return "写入文件失败"+ e.getMessage();
        }
    }

}
