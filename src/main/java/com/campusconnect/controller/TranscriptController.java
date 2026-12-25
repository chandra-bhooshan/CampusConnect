package com.campusconnect.controller;

import com.campusconnect.model.Enrollment;
import com.campusconnect.model.Student;
import com.campusconnect.model.TranscriptCredential;
import com.campusconnect.service.StudentService;
import com.campusconnect.service.TranscriptService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;
import java.util.List;
import java.util.Optional;

@Controller
public class TranscriptController {

    @Value("${app.base-url:}")
    private String configuredBaseUrl;

    private final TranscriptService transcriptService;
    private final StudentService studentService;

    public TranscriptController(TranscriptService transcriptService, StudentService studentService) {
        this.transcriptService = transcriptService;
        this.studentService = studentService;
    }

    @ModelAttribute("activePage")
    public String activePage(HttpServletRequest request) {
        if (request == null) return "";
        String path = request.getServletPath();
        if (path == null) return "";
        if (path.startsWith("/verify")) return "verify";
        if (path.startsWith("/students")) return "students";
        return "";
    }

    @GetMapping("/students/{id}/transcript")
    public ResponseEntity<byte[]> downloadTranscript(@PathVariable Long id, HttpServletRequest request) {
        Student student = studentService.findById(id);

        String baseUrl = resolveBaseUrl(request);
        byte[] pdfBytes = transcriptService.generateTranscriptPdf(id, baseUrl);

        String safeName = student.getName() != null
                ? student.getName().replaceAll("[^a-zA-Z0-9_-]", "_")
                : "Student";
        String filename = "Transcript_" + safeName + "_" + student.getId() + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    private String resolveBaseUrl(HttpServletRequest request) {
        if (configuredBaseUrl != null && !configuredBaseUrl.isBlank()) {
            return configuredBaseUrl.trim().replaceAll("/+$", "");
        }

        String scheme = request.getScheme();
        String serverName = request.getServerName();
        int serverPort = request.getServerPort();
        String contextPath = request.getContextPath();

        // If accessed as localhost or 127.0.0.1 on the PC, replace with the PC's actual Wi-Fi/LAN IP
        // so that phones scanning the QR code reach this PC instead of their own localhost!
        if ("localhost".equalsIgnoreCase(serverName) || "127.0.0.1".equals(serverName)) {
            String lanIp = getLocalLanIp();
            if (lanIp != null && !lanIp.isBlank() && !"127.0.0.1".equals(lanIp)) {
                serverName = lanIp;
            }
        }

        String portPart = (serverPort == 80 || serverPort == 443) ? "" : ":" + serverPort;
        return scheme + "://" + serverName + portPart + contextPath;
    }

    private String getLocalLanIp() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp() || iface.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "localhost";
        }
    }

    @GetMapping("/verify")
    public String verifyHome(@RequestParam(value = "id", required = false) String queryId, Model model) {
        if (queryId != null && !queryId.isBlank()) {
            return "redirect:/verify/" + queryId.trim();
        }
        model.addAttribute("hasSearched", false);
        return "verify";
    }

    @PostMapping("/verify/search")
    public String handleSearch(@RequestParam("credentialId") String credentialId) {
        if (credentialId == null || credentialId.isBlank()) {
            return "redirect:/verify";
        }
        return "redirect:/verify/" + credentialId.trim();
    }

    @GetMapping("/verify/{credentialId}")
    public String verifyCredential(@PathVariable String credentialId, Model model) {
        model.addAttribute("hasSearched", true);
        model.addAttribute("searchedId", credentialId);

        Optional<TranscriptCredential> optionalCred = transcriptService.findByCredentialId(credentialId);

        if (optionalCred.isPresent()) {
            TranscriptCredential credential = optionalCred.get();
            Student student = credential.getStudent();
            List<Enrollment> enrollments = transcriptService.getEnrollmentsForStudent(student.getId());

            model.addAttribute("verified", true);
            model.addAttribute("credential", credential);
            model.addAttribute("student", student);
            model.addAttribute("enrollments", enrollments);
        } else {
            model.addAttribute("verified", false);
        }

        return "verify";
    }
}
