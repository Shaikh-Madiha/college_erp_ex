package in.college.erp.modules.fees.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import in.college.erp.modules.fees.dto.FeeReceiptDto;
import in.college.erp.modules.fees.dto.FeeStructureItemDto;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class FeeReceiptPdfService {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm").withZone(ZoneId.systemDefault());

    public byte[] generateReceiptPdf(FeeReceiptDto receipt) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 40, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(15, 23, 42));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(100, 116, 139));
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(30, 41, 59));
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, new Color(71, 85, 105));
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(15, 23, 42));
            Font totalFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(5, 150, 105));

            Paragraph header = new Paragraph(receipt.getCollegeName(), titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            doc.add(header);

            String subInfo = (receipt.getCollegeAddress() != null ? receipt.getCollegeAddress() : "")
                    + (receipt.getCollegeEmail() != null ? " | " + receipt.getCollegeEmail() : "");
            if (!subInfo.isBlank()) {
                Paragraph sub = new Paragraph(subInfo, subtitleFont);
                sub.setAlignment(Element.ALIGN_CENTER);
                doc.add(sub);
            }

            Paragraph docTitle = new Paragraph("\nOFFICIAL FEE PAYMENT RECEIPT\n\n", sectionFont);
            docTitle.setAlignment(Element.ALIGN_CENTER);
            doc.add(docTitle);

            PdfPTable metaTable = new PdfPTable(4);
            metaTable.setWidthPercentage(100);
            metaTable.setSpacingAfter(14f);
            addCell(metaTable, "Receipt Number", labelFont, true);
            addCell(metaTable, receipt.getReceiptNumber(), valueFont, false);
            addCell(metaTable, "Payment Date", labelFont, true);
            addCell(metaTable, receipt.getPaymentDate() != null ? DATE_FMT.format(receipt.getPaymentDate()) : "—", valueFont, false);

            addCell(metaTable, "Student Name", labelFont, true);
            addCell(metaTable, receipt.getStudentName(), valueFont, false);
            addCell(metaTable, "Enrolment No", labelFont, true);
            addCell(metaTable, receipt.getEnrolmentNo(), valueFont, false);

            addCell(metaTable, "Program", labelFont, true);
            addCell(metaTable, receipt.getProgramName() + " (Sem " + receipt.getSemesterNumber() + ")", valueFont, false);
            addCell(metaTable, "Payment Mode", labelFont, true);
            addCell(metaTable, receipt.getPaymentMode() + " (" + receipt.getStatus() + ")", valueFont, false);

            addCell(metaTable, "Fee Structure", labelFont, true);
            addCell(metaTable, receipt.getFeeStructureName(), valueFont, false);
            addCell(metaTable, "Transaction Ref", labelFont, true);
            addCell(metaTable, receipt.getTransactionReference() != null ? receipt.getTransactionReference() : "CASH", valueFont, false);

            doc.add(metaTable);

            Paragraph breakdownTitle = new Paragraph("Fee Breakdown & Ledger Summary\n", sectionFont);
            breakdownTitle.setSpacingAfter(6f);
            doc.add(breakdownTitle);

            PdfPTable itemsTable = new PdfPTable(3);
            itemsTable.setWidthPercentage(100);
            itemsTable.setWidths(new float[]{2f, 5f, 2.5f});
            itemsTable.setSpacingAfter(14f);

            addCell(itemsTable, "Code", labelFont, true);
            addCell(itemsTable, "Fee Head", labelFont, true);
            addCell(itemsTable, "Amount (INR)", labelFont, true);

            if (receipt.getBreakdown() != null) {
                for (FeeStructureItemDto item : receipt.getBreakdown()) {
                    addCell(itemsTable, item.getFeeHeadCode(), valueFont, false);
                    addCell(itemsTable, item.getFeeHeadName(), valueFont, false);
                    addCell(itemsTable, formatAmount(item.getAmount()), valueFont, false);
                }
            }

            addSummaryRow(itemsTable, "Gross Fee Structure", receipt.getTotalFeeAmount(), labelFont, valueFont);
            if (receipt.getDiscountAmount() != null && receipt.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0) {
                addSummaryRow(itemsTable, "Discount Applied (-)", receipt.getDiscountAmount(), labelFont, valueFont);
            }
            if (receipt.getScholarshipAmount() != null && receipt.getScholarshipAmount().compareTo(BigDecimal.ZERO) > 0) {
                addSummaryRow(itemsTable, "Scholarship Applied (-)", receipt.getScholarshipAmount(), labelFont, valueFont);
            }
            if (receipt.getLateFeeAmount() != null && receipt.getLateFeeAmount().compareTo(BigDecimal.ZERO) > 0) {
                addSummaryRow(itemsTable, "Late Fee (+)", receipt.getLateFeeAmount(), labelFont, valueFont);
            }
            addSummaryRow(itemsTable, "Amount Paid (This Receipt)", receipt.getAmountPaidThisTransaction(), labelFont, totalFont);
            addSummaryRow(itemsTable, "Total Paid Till Date", receipt.getTotalPaidTillDate(), labelFont, valueFont);
            addSummaryRow(itemsTable, "Remaining Balance", receipt.getRemainingBalance(), labelFont, valueFont);

            doc.add(itemsTable);

            Paragraph footer = new Paragraph(
                    "This is a system-generated receipt issued by " + receipt.getCollegeName() + ".",
                    subtitleFont
            );
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate fee receipt PDF", e);
        }
    }

    private void addSummaryRow(PdfPTable table, String label, BigDecimal amount, Font labelFont, Font valFont) {
        PdfPCell empty = new PdfPCell(new Phrase("", labelFont));
        empty.setPadding(6f);
        table.addCell(empty);
        addCell(table, label, labelFont, true);
        addCell(table, formatAmount(amount), valFont, false);
    }

    private void addCell(PdfPTable table, String text, Font font, boolean shaded) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "—", font));
        cell.setPadding(6f);
        if (shaded) {
            cell.setBackgroundColor(new Color(248, 250, 252));
        }
        table.addCell(cell);
    }

    private String formatAmount(BigDecimal value) {
        return "INR " + (value != null ? value.setScale(2) : "0.00");
    }
}
