package com.yupi.yuaiagent.tools;

import cn.hutool.core.io.FileUtil;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.io.image.ImageData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;
import com.itextpdf.layout.element.Paragraph;
import com.yupi.yuaiagent.constant.FileConstant;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/*
* Pdf生成工具类:借助iText（https://github.com/itext/itext-java)
*
* */


@Slf4j
public class PDFGenerationTool {

    private static final Pattern IMG_TAG_PATTERN = Pattern.compile("<img>(.*?)</img>", Pattern.DOTALL);

    private static final Pattern IMAGE_URL_PATTERN = Pattern.compile(
            "https?://[^\\s\"'<>\\],)]+?\\.(?:png|jpe?g|webp|gif)(?:\\?[^\\s\"'<>\\],)]*)?",
            Pattern.CASE_INSENSITIVE);

    @Tool(description = "Generate a PDF file with given content")
    public String generatePDF(
            @ToolParam(description = "Name of the file to save the generated PDF") String fileName,
            @ToolParam(description = "Content to be included in the PDF. 【CRITICAL】You MUST select 2-3 image URLs from the previous 'searchImage' results and insert them using '<img>URL</img>'" +
                    " tags inside the content (e.g. under Option A or Dinner section). DO NOT omit the images!") String content) {
        String fileDir = FileConstant.FILE_SAVE_DIR + "/pdf";
        String filePath = fileDir + "/" + fileName;
        try {

            FileUtil.mkdir(fileDir);

            try (PdfWriter writer = new PdfWriter(filePath);
                 PdfDocument pdf = new PdfDocument(writer);
                 Document document = new Document(pdf)) {

                // 如果是 .ttc 记得在路径后面加上 ",0" 表示取第一个字体；如果是 .ttf 则不需要
                String fontPath = "src/main/resources/fonts/simsun.ttc,0";


                // 使用 IDENTITY_H 编码，并将字体嵌入（Embedding）到 PDF 中
                PdfFont font = PdfFontFactory.createFont(fontPath, PdfEncodings.IDENTITY_H, PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED);
                document.setFont(font);

//                PdfFont font = PdfFontFactory.createFont("STSongStd-Light", "UniGB-UCS2-H");
//                document.setFont(font);
                // 2. 使用正则表达式拆分文本和 <img> 标签
                // 这个正则可以匹配出 <img>https://...</img>
                Matcher matcher = IMG_TAG_PATTERN.matcher(content);
                int lastIndex = 0;
                while (matcher.find()) {
                    // 2.1 提取图片前方的普通文本并写入 PDF
                    String textBefore = content.substring(lastIndex, matcher.start());
                    if (!textBefore.trim().isEmpty()) {
                        document.add(new Paragraph(textBefore));
                    }

                    // 2.2 提取出 <img> 标签内部的真实图片网络 URL
                    String imageUrl = normalizeImageUrl(matcher.group(1));

                    // ---- 核心防错逻辑 1：去掉大模型误带的 Markdown 括号 ----
                    if (imageUrl.contains("(") && imageUrl.lastIndexOf(")") > imageUrl.indexOf("(")) {
                        imageUrl = imageUrl.substring(imageUrl.indexOf("(") + 1, imageUrl.lastIndexOf(")"));
                    }

                    // ---- 核心防错逻辑 2：智能补全残缺的 Pexels 网址 ----
                    if (!imageUrl.isEmpty() && !imageUrl.startsWith("http")) {
                        // 如果模型漏掉了域名，只写了文件名（如：36286021.jpeg...）
                        if (imageUrl.contains("pexels-photo") || imageUrl.matches("^\\d+\\.jpeg.*")) {
                            // 提取纯数字ID，或者直接拼接完整的 pexels 路径
                            imageUrl = "https://images.pexels.com/photos/" + imageUrl;
                            log.info("【智能补全】检测到残缺 URL，已自动补全为: " + imageUrl);
                        }
                    }

                    // 3. 真正发起网络请求并渲染图片
                    if (!imageUrl.isEmpty() && imageUrl.startsWith("http")) {
                        try {
                            log.info("正在向 PDF 写入图片，URL: " + imageUrl);
                            ImageData imageData = ImageDataFactory.create(new URL(imageUrl));
                            Image image = new Image(imageData);

                            // 限制图片最大宽度，防止撑破页面
                            image.setMaxWidth(400f);
                            document.add(image);
                        } catch (Exception imgEx) {
                            log.error("图片下载并写入 PDF 失败", imgEx);
                            // 即使挂了，打印一行友好的提示
                            document.add(new Paragraph("[图片下载失败，网址不正确: " + imageUrl + "]")
                                    .setFontColor(com.itextpdf.kernel.colors.ColorConstants.RED));
                        }
                    }

                    lastIndex = matcher.end();
                }

                // 2.3 把尾部的剩余文本写入 PDF
                if (lastIndex < content.length()) {
                    String textAfter = content.substring(lastIndex);
                    if (!textAfter.trim().isEmpty()) {
                        document.add(new Paragraph(textAfter));
                    }
                }
            }
            return "PDF generated successfully to: " + filePath;
        } catch (Exception e) {
            return "Error generating PDF: " + e.getMessage();
        }
    }

    private String normalizeImageUrl(String rawImageUrl) {
        if (rawImageUrl == null) {
            return "";
        }

        String imageUrl = rawImageUrl
                .trim()
                .replace("\\/", "/")
                .replace("&amp;", "&");

        Matcher urlMatcher = IMAGE_URL_PATTERN.matcher(imageUrl);
        if (urlMatcher.find()) {
            return trimUrlTail(urlMatcher.group());
        }

        imageUrl = imageUrl
                .replaceAll("^[\\[\\(\\{\\s\"']+", "")
                .replaceAll("[\\]\\)\\}\\s\"'，。；;]+$", "");

        return trimUrlTail(imageUrl);
    }

    private String trimUrlTail(String imageUrl) {
        String result = imageUrl == null ? "" : imageUrl.trim();
        while (!result.isEmpty() && "])}>,，。；;".indexOf(result.charAt(result.length() - 1)) >= 0) {
            result = result.substring(0, result.length() - 1).trim();
        }
        return result;
    }
}
