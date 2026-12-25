package com.campusconnect.controller;

import com.campusconnect.service.AiAgentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
public class AiAgentController {

    private final AiAgentService aiAgentService;

    public AiAgentController(AiAgentService aiAgentService) {
        this.aiAgentService = aiAgentService;
    }

    @ModelAttribute("activePage")
    public String activePage(HttpServletRequest request) {
        if (request == null) return "";
        String path = request.getServletPath();
        if (path == null) return "";
        if (path.startsWith("/copilot")) return "copilot";
        return "";
    }

    @PostMapping("/api/agent/chat")
    @ResponseBody
    public ResponseEntity<AiAgentService.ChatResponse> chat(@RequestBody Map<String, String> payload) {
        String message = payload.get("message");
        AiAgentService.ChatResponse response = aiAgentService.processPrompt(message);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/copilot")
    public String copilotPage(Model model) {
        model.addAttribute("pageTitle", "CampusCopilot AI Agent");
        return "copilot";
    }
}
