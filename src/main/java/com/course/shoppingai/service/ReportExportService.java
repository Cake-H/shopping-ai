package com.course.shoppingai.service;

import com.course.shoppingai.model.ReportResponse;
import com.course.shoppingai.model.ReportSection;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReportExportService {

    public byte[] exportWord(ReportResponse report) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            addTitle(doc, report.title());
            addMeta(doc, "生成方式：" + report.generatedBy());
            addMeta(doc, "导出时间：" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
            addHeading(doc, "执行摘要");
            addParagraph(doc, report.summary());
            if (report.sections() != null) {
                for (ReportSection section : report.sections()) {
                    addHeading(doc, section.title());
                    addBullets(doc, section.items());
                }
            }
            addHeading(doc, "运营建议");
            addBullets(doc, report.recommendations());
            addHeading(doc, "模型说明");
            addParagraph(doc, report.modelStatus());
            doc.write(out);
            return out.toByteArray();
        }
    }

    private void addTitle(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setAlignment(ParagraphAlignment.CENTER);
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setBold(true);
        run.setFontSize(18);
        run.setFontFamily("微软雅黑");
    }

    private void addMeta(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setFontSize(10);
        run.setColor("666666");
        run.setFontFamily("微软雅黑");
    }

    private void addHeading(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        p.setSpacingBefore(200);
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setBold(true);
        run.setFontSize(14);
        run.setFontFamily("微软雅黑");
    }

    private void addParagraph(XWPFDocument doc, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        XWPFParagraph p = doc.createParagraph();
        XWPFRun run = p.createRun();
        run.setText(text);
        run.setFontSize(11);
        run.setFontFamily("微软雅黑");
    }

    private void addBullets(XWPFDocument doc, List<String> items) {
        if (items == null) {
            return;
        }
        for (String item : items) {
            XWPFParagraph p = doc.createParagraph();
            p.setIndentationLeft(400);
            XWPFRun run = p.createRun();
            run.setText("• " + item);
            run.setFontSize(11);
            run.setFontFamily("微软雅黑");
        }
    }
}
