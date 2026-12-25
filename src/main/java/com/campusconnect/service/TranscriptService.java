package com.campusconnect.service;

import com.campusconnect.model.Course;
import com.campusconnect.model.Enrollment;
import com.campusconnect.model.Student;
import com.campusconnect.model.TranscriptCredential;
import com.campusconnect.repository.EnrollmentRepository;
import com.campusconnect.repository.StudentRepository;
import com.campusconnect.repository.TranscriptCredentialRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class TranscriptService {

    private final StudentRepository studentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TranscriptCredentialRepository credentialRepository;
    private final QrCodeService qrCodeService;

    private static final Color COLOR_NAVY = new Color(0x22, 0x23, 0x3E);
    private static final Color COLOR_PURPLE = new Color(0x65, 0x58, 0xD3);
    private static final Color COLOR_MUTED = new Color(0x77, 0x7B, 0x91);
    private static final Color COLOR_BORDER = new Color(0xEC, 0xEC, 0xF3);
    private static final Color COLOR_TH_BG = new Color(0xF4, 0xF3, 0xFF);
    private static final Color COLOR_ZEBRA = new Color(0xFA, 0xFA, 0xFD);

    public TranscriptService(StudentRepository studentRepository,
                             EnrollmentRepository enrollmentRepository,
                             TranscriptCredentialRepository credentialRepository,
                             QrCodeService qrCodeService) {
        this.studentRepository = studentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.credentialRepository = credentialRepository;
        this.qrCodeService = qrCodeService;
    }

    public TranscriptCredential issueOrGetCredential(Student student, List<Enrollment> enrollments) {
        int totalCredits = enrollments.stream().mapToInt(e -> e.getCourse().getCredits()).sum();
        int totalCourses = enrollments.size();

        String hash = computeDocumentHash(student, enrollments, totalCredits);

        // Check if student already has a valid credential matching this exact hash
        List<TranscriptCredential> existing = credentialRepository.findByStudentIdOrderByIssuedAtDesc(student.getId());
        for (TranscriptCredential cred : existing) {
            if (cred.getDocumentHash().equals(hash)) {
                return cred;
            }
        }

        // Issue new credential
        String randomSuffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String credentialId = "CC-" + String.format("%04d", student.getId()) + "-" + randomSuffix;

        TranscriptCredential credential = new TranscriptCredential(
                credentialId,
                student,
                LocalDateTime.now(),
                totalCredits,
                totalCourses,
                hash,
                "VERIFIED"
        );

        return credentialRepository.save(credential);
    }

    @Transactional(readOnly = true)
    public Optional<TranscriptCredential> findByCredentialId(String credentialId) {
        if (credentialId == null || credentialId.isBlank()) {
            return Optional.empty();
        }
        return credentialRepository.findByCredentialIdIgnoreCase(credentialId.trim());
    }

    @Transactional(readOnly = true)
    public List<Enrollment> getEnrollmentsForStudent(Long studentId) {
        return enrollmentRepository.findByStudentIdOrderByCourseCodeAsc(studentId);
    }

    public byte[] generateTranscriptPdf(Long studentId, String verificationBaseUrl) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found with ID: " + studentId));

        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdOrderByCourseCodeAsc(studentId);
        TranscriptCredential credential = issueOrGetCredential(student, enrollments);

        String verifyUrl = verificationBaseUrl.replaceAll("/+$", "") + "/verify/" + credential.getCredentialId();
        byte[] qrCodeImageBytes = qrCodeService.generateQrCodeImage(verifyUrl, 160, 160);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            // Setup Fonts
            Font fontTitle = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, COLOR_NAVY);
            Font fontSubtitle = FontFactory.getFont(FontFactory.HELVETICA, 10, COLOR_MUTED);
            Font fontHeader = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, COLOR_NAVY);
            Font fontBody = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font fontSmall = FontFactory.getFont(FontFactory.HELVETICA, 8, COLOR_MUTED);
            Font fontSmallBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, COLOR_PURPLE);

            // 1. Institution Header Table
            PdfPTable headerTable = new PdfPTable(2);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{70, 30});

            PdfPCell titleCell = new PdfPCell();
            titleCell.setBorder(Rectangle.NO_BORDER);
            Paragraph pTitle = new Paragraph("CampusConnect", fontTitle);
            Paragraph pSub = new Paragraph("OFFICIAL ACADEMIC TRANSCRIPT & CREDENTIAL", fontSubtitle);
            pSub.setSpacingBefore(3);
            titleCell.addElement(pTitle);
            titleCell.addElement(pSub);
            headerTable.addCell(titleCell);

            PdfPCell badgeCell = new PdfPCell();
            badgeCell.setBorder(Rectangle.NO_BORDER);
            badgeCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph pStatus = new Paragraph("AUTHENTIC RECORD", fontSmallBold);
            pStatus.setAlignment(Element.ALIGN_RIGHT);
            Paragraph pDate = new Paragraph("Issued: " + credential.getIssuedAt().format(DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm")), fontSmall);
            pDate.setAlignment(Element.ALIGN_RIGHT);
            Paragraph pId = new Paragraph("ID: " + credential.getCredentialId(), fontSmallBold);
            pId.setAlignment(Element.ALIGN_RIGHT);
            badgeCell.addElement(pStatus);
            badgeCell.addElement(pId);
            badgeCell.addElement(pDate);
            headerTable.addCell(badgeCell);

            document.add(headerTable);

            // Divider Line
            document.add(createDivider());

            // 2. Student Info Card
            PdfPTable infoTable = new PdfPTable(4);
            infoTable.setWidthPercentage(100);
            infoTable.setWidths(new float[]{25, 25, 25, 25});
            infoTable.setSpacingBefore(10);
            infoTable.setSpacingAfter(15);

            addInfoCell(infoTable, "STUDENT NAME", student.getName(), fontSmall, fontBold);
            addInfoCell(infoTable, "STUDENT ID", "CC-STU-" + String.format("%04d", student.getId()), fontSmall, fontBold);
            addInfoCell(infoTable, "DEPARTMENT", student.getDepartment(), fontSmall, fontBold);
            addInfoCell(infoTable, "SEMESTER", "Semester " + student.getSemester(), fontSmall, fontBold);

            addInfoCell(infoTable, "EMAIL ADDRESS", student.getEmail(), fontSmall, fontBold);
            addInfoCell(infoTable, "TOTAL COURSES", String.valueOf(credential.getTotalCourses()), fontSmall, fontBold);
            addInfoCell(infoTable, "CREDITS EARNED", String.valueOf(credential.getTotalCredits()) + " Credits", fontSmall, fontBold);
            addInfoCell(infoTable, "STATUS", "Active / Good Standing", fontSmall, fontBold);

            document.add(infoTable);

            // 3. Courses Table
            Paragraph coursesHeading = new Paragraph("ENROLLED COURSES & ACADEMIC CREDITS", fontHeader);
            coursesHeading.setSpacingBefore(5);
            coursesHeading.setSpacingAfter(8);
            document.add(coursesHeading);

            PdfPTable courseTable = new PdfPTable(4);
            courseTable.setWidthPercentage(100);
            courseTable.setWidths(new float[]{20, 50, 15, 15});
            courseTable.setHeaderRows(1);

            addTableHeader(courseTable, "COURSE CODE", fontSmallBold);
            addTableHeader(courseTable, "COURSE TITLE", fontSmallBold);
            addTableHeader(courseTable, "CREDITS", fontSmallBold);
            addTableHeader(courseTable, "ENROLLED ON", fontSmallBold);

            if (enrollments.isEmpty()) {
                PdfPCell emptyCell = new PdfPCell(new Phrase("No course enrollments on official record.", fontBody));
                emptyCell.setColspan(4);
                emptyCell.setPadding(12);
                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                courseTable.addCell(emptyCell);
            } else {
                int row = 0;
                for (Enrollment enrollment : enrollments) {
                    Course course = enrollment.getCourse();
                    Color bg = (row % 2 == 0) ? Color.WHITE : COLOR_ZEBRA;
                    row++;

                    addTableCell(courseTable, course.getCode(), fontBold, bg, Element.ALIGN_LEFT);
                    addTableCell(courseTable, course.getTitle(), fontBody, bg, Element.ALIGN_LEFT);
                    addTableCell(courseTable, String.valueOf(course.getCredits()), fontBody, bg, Element.ALIGN_CENTER);
                    String dateStr = enrollment.getEnrolledOn() != null ? enrollment.getEnrolledOn().toString() : "N/A";
                    addTableCell(courseTable, dateStr, fontSmall, bg, Element.ALIGN_CENTER);
                }

                // Summary Total Row
                PdfPCell totalLabelCell = new PdfPCell(new Phrase("TOTAL ACCUMULATED CREDITS", fontBold));
                totalLabelCell.setColspan(2);
                totalLabelCell.setPadding(8);
                totalLabelCell.setBackgroundColor(COLOR_TH_BG);
                courseTable.addCell(totalLabelCell);

                PdfPCell totalValCell = new PdfPCell(new Phrase(credential.getTotalCredits() + " Credits", fontBold));
                totalValCell.setPadding(8);
                totalValCell.setBackgroundColor(COLOR_TH_BG);
                totalValCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                courseTable.addCell(totalValCell);

                PdfPCell totalEmpty = new PdfPCell(new Phrase("", fontBody));
                totalEmpty.setBackgroundColor(COLOR_TH_BG);
                courseTable.addCell(totalEmpty);
            }

            document.add(courseTable);

            // Divider Line
            document.add(createDivider());

            // 4. Digital Verification & QR Section
            PdfPTable footerTable = new PdfPTable(2);
            footerTable.setWidthPercentage(100);
            footerTable.setWidths(new float[]{75, 25});
            footerTable.setSpacingBefore(12);

            PdfPCell verifyDetailsCell = new PdfPCell();
            verifyDetailsCell.setBorder(Rectangle.NO_BORDER);

            Paragraph pVerifyTitle = new Paragraph("INSTANT DIGITAL VERIFICATION", fontHeader);
            Paragraph pVerifyDesc = new Paragraph(
                    "This official transcript includes an encrypted digital fingerprint. Anyone can instantly verify its authenticity by scanning the QR code or visiting our verification portal.",
                    fontSmall
            );
            pVerifyDesc.setSpacingBefore(3);

            Paragraph pCredInfo = new Paragraph("Credential ID: " + credential.getCredentialId(), fontBold);
            pCredInfo.setSpacingBefore(6);

            Paragraph pHash = new Paragraph("SHA-256 Fingerprint: " + credential.getDocumentHash(), fontSmall);
            pHash.setSpacingBefore(2);

            Paragraph pPortal = new Paragraph("Verify at: " + verifyUrl, fontSmallBold);
            pPortal.setSpacingBefore(2);

            verifyDetailsCell.addElement(pVerifyTitle);
            verifyDetailsCell.addElement(pVerifyDesc);
            verifyDetailsCell.addElement(pCredInfo);
            verifyDetailsCell.addElement(pHash);
            verifyDetailsCell.addElement(pPortal);
            footerTable.addCell(verifyDetailsCell);

            PdfPCell qrCell = new PdfPCell();
            qrCell.setBorder(Rectangle.NO_BORDER);
            qrCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            qrCell.setVerticalAlignment(Element.ALIGN_MIDDLE);

            Image qrImage = Image.getInstance(qrCodeImageBytes);
            qrImage.scaleToFit(110, 110);
            qrImage.setAlignment(Element.ALIGN_RIGHT);
            qrCell.addElement(qrImage);

            Paragraph qrCaption = new Paragraph("Scan with Phone Camera", fontSmall);
            qrCaption.setAlignment(Element.ALIGN_RIGHT);
            qrCaption.setSpacingBefore(4);
            qrCell.addElement(qrCaption);

            footerTable.addCell(qrCell);

            document.add(footerTable);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error rendering transcript PDF: " + e.getMessage(), e);
        }
    }

    private void addInfoCell(PdfPTable table, String label, String value, Font fontLabel, Font fontVal) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(6);
        cell.setBorderColor(COLOR_BORDER);
        cell.setBackgroundColor(COLOR_ZEBRA);

        Paragraph pLabel = new Paragraph(label, fontLabel);
        Paragraph pVal = new Paragraph(value != null ? value : "N/A", fontVal);
        pVal.setSpacingBefore(2);

        cell.addElement(pLabel);
        cell.addElement(pVal);
        table.addCell(cell);
    }

    private void addTableHeader(PdfPTable table, String title, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(title, font));
        cell.setBackgroundColor(COLOR_TH_BG);
        cell.setBorderColor(COLOR_BORDER);
        cell.setPadding(8);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String text, Font font, Color bg, int align) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(COLOR_BORDER);
        cell.setPadding(7);
        cell.setHorizontalAlignment(align);
        table.addCell(cell);
    }

    private Paragraph createDivider() {
        Paragraph divider = new Paragraph(" ");
        divider.setSpacingBefore(8);
        divider.setSpacingAfter(8);
        return divider;
    }

    private String computeDocumentHash(Student student, List<Enrollment> enrollments, int totalCredits) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            StringBuilder sb = new StringBuilder();
            sb.append(student.getId()).append("|")
              .append(student.getName()).append("|")
              .append(student.getEmail()).append("|")
              .append(student.getDepartment()).append("|")
              .append(student.getSemester()).append("|")
              .append(totalCredits).append("|");

            for (Enrollment e : enrollments) {
                sb.append(e.getCourse().getCode()).append("-").append(e.getCourse().getCredits()).append(";");
            }

            byte[] hashBytes = digest.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return UUID.randomUUID().toString().replace("-", "");
        }
    }
}
