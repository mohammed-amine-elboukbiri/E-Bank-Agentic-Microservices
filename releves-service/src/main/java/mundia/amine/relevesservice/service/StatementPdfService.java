package mundia.amine.relevesservice.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import mundia.amine.relevesservice.entities.MonthlyStatement;
import mundia.amine.relevesservice.entities.StatementLine;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
public class StatementPdfService {

    private static final Color PRIMARY = new Color(15, 41, 77);
    private static final Color LIGHT_BG = new Color(240, 244, 250);
    private static final Color BORDER = new Color(210, 218, 230);
    private static final Color CREDIT_COLOR = new Color(20, 120, 65);
    private static final Color DEBIT_COLOR = new Color(175, 45, 45);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneOffset.UTC);

    public byte[] renderPdf(MonthlyStatement statement) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, PRIMARY);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, PRIMARY);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.DARK_GRAY);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

            // Header
            Paragraph title = new Paragraph("E-BANK — RELEVÉ DE COMPTE MENSUEL", titleFont);
            title.setSpacingAfter(4);
            doc.add(title);

            Paragraph period = new Paragraph("Période : " + statement.getStatementMonth()
                    + "   |   Généré le : " + DATE_FMT.format(statement.getGeneratedAt()) + " UTC", subtitleFont);
            period.setSpacingAfter(14);
            doc.add(period);

            // Client & Account info table
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(14);
            addInfoCell(infoTable, "Titulaire du compte", statement.getCustomerName() + " (Client #" + statement.getCustomerId() + ")", labelFont, valueFont);
            addInfoCell(infoTable, "Type de compte", statement.getAccountType(), labelFont, valueFont);
            addInfoCell(infoTable, "Identifiant du compte", statement.getAccountId(), labelFont, valueFont);
            addInfoCell(infoTable, "Nombre d'opérations", String.valueOf(statement.getOperationCount()), labelFont, valueFont);
            doc.add(infoTable);

            // Summary KPIs
            Paragraph summaryTitle = new Paragraph("Synthèse du mois", sectionFont);
            summaryTitle.setSpacingAfter(6);
            doc.add(summaryTitle);

            PdfPTable summaryTable = new PdfPTable(4);
            summaryTable.setWidthPercentage(100);
            summaryTable.setSpacingAfter(16);
            addSummaryCell(summaryTable, "Solde d'ouverture", formatAmount(statement.getOpeningBalance()), PRIMARY, labelFont);
            addSummaryCell(summaryTable, "Total crédits", "+ " + formatAmount(statement.getTotalCredits()), CREDIT_COLOR, labelFont);
            addSummaryCell(summaryTable, "Total débits", "- " + formatAmount(statement.getTotalDebits()), DEBIT_COLOR, labelFont);
            addSummaryCell(summaryTable, "Solde de clôture", formatAmount(statement.getClosingBalance()), PRIMARY, labelFont);
            doc.add(summaryTable);

            // Operations table
            Paragraph opsTitle = new Paragraph("Détail des opérations", sectionFont);
            opsTitle.setSpacingAfter(6);
            doc.add(opsTitle);

            PdfPTable opsTable = new PdfPTable(new float[]{2.1f, 1.3f, 3.3f, 1.6f, 1.7f});
            opsTable.setWidthPercentage(100);
            String[] headers = {"Date (UTC)", "Type", "Description", "Montant", "Solde après"};
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
                cell.setBackgroundColor(PRIMARY);
                cell.setPadding(6);
                cell.setBorderColor(PRIMARY);
                if (h.equals("Montant") || h.equals("Solde après")) {
                    cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                }
                opsTable.addCell(cell);
            }

            int idx = 0;
            for (StatementLine line : statement.getLines()) {
                Color rowBg = (idx++ % 2 == 0) ? Color.WHITE : LIGHT_BG;
                boolean isCredit = "CREDIT".equalsIgnoreCase(line.getType());
                Font amountFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, isCredit ? CREDIT_COLOR : DEBIT_COLOR);

                addOpCell(opsTable, DATE_FMT.format(line.getOperationDate()), valueFont, rowBg, Element.ALIGN_LEFT);
                addOpCell(opsTable, isCredit ? "CRÉDIT" : "DÉBIT", valueFont, rowBg, Element.ALIGN_LEFT);
                addOpCell(opsTable, line.getDescription() == null ? "-" : line.getDescription(), valueFont, rowBg, Element.ALIGN_LEFT);
                addOpCell(opsTable, (isCredit ? "+ " : "- ") + formatAmount(line.getAmount()), amountFont, rowBg, Element.ALIGN_RIGHT);
                addOpCell(opsTable, formatAmount(line.getBalanceAfter()), valueFont, rowBg, Element.ALIGN_RIGHT);
            }
            doc.add(opsTable);

            Paragraph footer = new Paragraph(
                    "Document généré automatiquement par releves-service (Spring Batch) — E-Bank Université Mundiapolis.",
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, Color.GRAY));
            footer.setSpacingBefore(18);
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Erreur lors de la génération du PDF : " + e.getMessage(), e);
        }
    }

    private void addInfoCell(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BORDER);
        cell.setBackgroundColor(LIGHT_BG);
        cell.setPadding(7);
        cell.addElement(new Phrase(label, labelFont));
        cell.addElement(new Phrase(value, valueFont));
        table.addCell(cell);
    }

    private void addSummaryCell(PdfPTable table, String label, String value, Color valueColor, Font labelFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BORDER);
        cell.setPadding(8);
        Paragraph pLabel = new Paragraph(label, labelFont);
        pLabel.setAlignment(Element.ALIGN_CENTER);
        Paragraph pVal = new Paragraph(value, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, valueColor));
        pVal.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pLabel);
        cell.addElement(pVal);
        table.addCell(cell);
    }

    private void addOpCell(PdfPTable table, String text, Font font, Color bg, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER);
        cell.setPadding(5);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private String formatAmount(BigDecimal value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        return df.format(value == null ? BigDecimal.ZERO : value) + " MAD";
    }
}
