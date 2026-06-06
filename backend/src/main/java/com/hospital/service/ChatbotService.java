package com.hospital.service;

import com.hospital.dto.ChatDto;
import com.hospital.entity.*;
import com.hospital.exception.ResourceNotFoundException;
import com.hospital.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Groq AI Chatbot Service — patient-aware conversational assistant.
 * 
 * Builds a system prompt containing the patient's medical context:
 * - Current medications and dosages
 * - Active treatments and diagnoses
 * - Medical history and allergies
 * 
 * Includes medical disclaimer in all responses.
 */
@Service
public class ChatbotService {

    private static final Logger log = LoggerFactory.getLogger(ChatbotService.class);

    @Value("${groq.api.key:}")
    private String apiKey;

    @Value("${groq.api.url}")
    private String apiUrl;

    @Value("${groq.api.model}")
    private String model;

    private final ChatMessageRepository chatMessageRepository;
    private final PatientRepository patientRepository;
    private final MedicationRepository medicationRepository;
    private final TreatmentRepository treatmentRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public ChatbotService(ChatMessageRepository chatMessageRepository,
                          PatientRepository patientRepository,
                          MedicationRepository medicationRepository,
                          TreatmentRepository treatmentRepository,
                          ObjectMapper objectMapper) {
        this.chatMessageRepository = chatMessageRepository;
        this.patientRepository = patientRepository;
        this.medicationRepository = medicationRepository;
        this.treatmentRepository = treatmentRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .build();
    }

    /**
     * Process a patient's chat message:
     * 1. Build patient-aware system prompt with medical context
     * 2. Include recent conversation history for continuity
     * 3. Send to Groq API and get response
     * 4. Save both messages to chat history
     */
    public ChatDto.ChatResponse chat(Long patientId, String userMessage) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + patientId));

        // Save user message
        ChatMessage userMsg = ChatMessage.builder()
                .patient(patient)
                .role(ChatMessage.MessageRole.USER)
                .message(userMessage)
                .build();
        chatMessageRepository.save(userMsg);

        // Build context and get AI response
        String aiResponse;
        try {
            if (apiKey == null || apiKey.isEmpty()) {
                aiResponse = getFallbackResponse(userMessage);
            } else {
                aiResponse = callGroqApi(patient, userMessage);
            }
        } catch (Exception e) {
            log.error("Groq API error: {}", e.getMessage());
            aiResponse = "I'm sorry, I'm having trouble connecting right now. Please try again later. " +
                    "If you need immediate medical assistance, please contact your healthcare provider directly.\n\n" +
                    "⚠️ *This chatbot is for informational purposes only and does not replace professional medical advice.*";
        }

        // Save assistant response
        ChatMessage assistantMsg = ChatMessage.builder()
                .patient(patient)
                .role(ChatMessage.MessageRole.ASSISTANT)
                .message(aiResponse)
                .build();
        chatMessageRepository.save(assistantMsg);

        return ChatDto.ChatResponse.builder()
                .reply(aiResponse)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /** Get chat history for a patient */
    public List<ChatDto.MessageResponse> getChatHistory(Long patientId) {
        return chatMessageRepository.findByPatientIdOrderByCreatedAtAsc(patientId)
                .stream()
                .map(msg -> ChatDto.MessageResponse.builder()
                        .role(msg.getRole().name())
                        .message(msg.getMessage())
                        .timestamp(msg.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    /** Call the Groq API with patient context */
    private String callGroqApi(Patient patient, String userMessage) throws Exception {
        String systemPrompt = buildSystemPrompt(patient);

        // Get recent conversation for context
        List<ChatMessage> recentMessages = chatMessageRepository
                .findTop20ByPatientIdOrderByCreatedAtDesc(patient.getId());
        Collections.reverse(recentMessages);

        // Build messages array
        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", model);
        requestBody.put("temperature", 0.7);
        requestBody.put("max_tokens", 1024);

        ArrayNode messagesArray = requestBody.putArray("messages");

        // System prompt with patient context
        ObjectNode systemMsg = objectMapper.createObjectNode();
        systemMsg.put("role", "system");
        systemMsg.put("content", systemPrompt);
        messagesArray.add(systemMsg);

        // Recent conversation history (last 10 messages for context)
        int historyLimit = Math.min(recentMessages.size(), 10);
        for (int i = Math.max(0, recentMessages.size() - historyLimit - 1); i < recentMessages.size() - 1; i++) {
            ChatMessage msg = recentMessages.get(i);
            ObjectNode historyMsg = objectMapper.createObjectNode();
            historyMsg.put("role", msg.getRole() == ChatMessage.MessageRole.USER ? "user" : "assistant");
            historyMsg.put("content", msg.getMessage());
            messagesArray.add(historyMsg);
        }

        // Current user message
        ObjectNode currentMsg = objectMapper.createObjectNode();
        currentMsg.put("role", "user");
        currentMsg.put("content", userMessage);
        messagesArray.add(currentMsg);

        // Make HTTP request to Groq
        String requestJson = objectMapper.writeValueAsString(requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            log.error("Groq API returned status {}: {}", response.statusCode(), response.body());
            throw new RuntimeException("Groq API error: " + response.statusCode());
        }

        // Parse response
        JsonNode responseJson = objectMapper.readTree(response.body());
        return responseJson.path("choices").path(0).path("message").path("content").asText();
    }

    /** Build system prompt with patient's medical context */
    private String buildSystemPrompt(Patient patient) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are a helpful, empathetic healthcare assistant for a hospital patient portal. ");
        sb.append("You are speaking with ").append(patient.getUser().getFullName()).append(".\n\n");

        sb.append("IMPORTANT RULES:\n");
        sb.append("1. Always include a disclaimer that you are an AI assistant and not a replacement for professional medical advice.\n");
        sb.append("2. Be helpful, clear, and compassionate in your responses.\n");
        sb.append("3. If the patient describes an emergency, advise them to call emergency services immediately.\n");
        sb.append("4. You can help with medication questions, health education, and appointment requests.\n");
        sb.append("5. Base your responses on the patient's actual medical records provided below.\n\n");

        // Patient information
        sb.append("=== PATIENT MEDICAL RECORDS ===\n");
        sb.append("Name: ").append(patient.getUser().getFullName()).append("\n");
        if (patient.getDateOfBirth() != null) sb.append("Date of Birth: ").append(patient.getDateOfBirth()).append("\n");
        if (patient.getBloodType() != null) sb.append("Blood Type: ").append(patient.getBloodType()).append("\n");
        if (patient.getAllergies() != null) sb.append("Allergies: ").append(patient.getAllergies()).append("\n");
        if (patient.getMedicalHistory() != null) sb.append("Medical History: ").append(patient.getMedicalHistory()).append("\n");

        // Current medications
        List<Medication> activeMeds = medicationRepository
                .findByPatientIdAndStatus(patient.getId(), Medication.MedicationStatus.ACTIVE);
        if (!activeMeds.isEmpty()) {
            sb.append("\n=== CURRENT MEDICATIONS ===\n");
            for (Medication med : activeMeds) {
                sb.append("- ").append(med.getName())
                        .append(" (").append(med.getDosage()).append(")")
                        .append(" - ").append(med.getFrequency())
                        .append(" since ").append(med.getStartDate());
                if (med.getNotes() != null) sb.append(" | Notes: ").append(med.getNotes());
                sb.append("\n");
            }
        }

        // Active treatments
        List<Treatment> activeTreatments = treatmentRepository
                .findByPatientIdAndStatus(patient.getId(), Treatment.TreatmentStatus.ACTIVE);
        if (!activeTreatments.isEmpty()) {
            sb.append("\n=== ACTIVE TREATMENTS ===\n");
            for (Treatment t : activeTreatments) {
                sb.append("- Diagnosis: ").append(t.getDiagnosis());
                if (t.getTreatmentPlan() != null) sb.append(" | Plan: ").append(t.getTreatmentPlan());
                if (t.getDoctorNotes() != null) sb.append(" | Doctor's Notes: ").append(t.getDoctorNotes());
                sb.append("\n");
            }
        }

        sb.append("\n=== END OF MEDICAL RECORDS ===\n");
        sb.append("\nUse the above medical context to provide personalized, relevant responses. ");
        sb.append("If asked about medications not in the patient's records, provide general information ");
        sb.append("but clarify that it's not part of their current prescription.");

        return sb.toString();
    }

    /** Fallback response when Groq API is not configured */
    private String getFallbackResponse(String userMessage) {
        String lower = userMessage.toLowerCase();
        if (lower.contains("medication") || lower.contains("medicine") || lower.contains("drug")) {
            return "I can help you with medication questions! However, the AI service is currently not configured. " +
                    "Please check your medication list in the Medications section of your dashboard for details about your prescriptions.\n\n" +
                    "⚠️ *This chatbot is for informational purposes only and does not replace professional medical advice.*";
        } else if (lower.contains("appointment") || lower.contains("schedule") || lower.contains("book")) {
            return "I'd love to help you with appointments! You can request an appointment through the Appointments section of your dashboard. " +
                    "The hospital staff will review and confirm your request.\n\n" +
                    "⚠️ *This chatbot is for informational purposes only and does not replace professional medical advice.*";
        } else if (lower.contains("emergency") || lower.contains("urgent") || lower.contains("911")) {
            return "🚨 If you are experiencing a medical emergency, please call 911 or go to your nearest emergency room immediately. " +
                    "Do not rely on this chatbot for emergency medical situations.\n\n" +
                    "⚠️ *This chatbot is for informational purposes only and does not replace professional medical advice.*";
        }
        return "Thank you for your message! The AI assistant is currently being configured. " +
                "In the meantime, you can:\n" +
                "- View your medications in the Medications section\n" +
                "- Check your appointments in the Appointments section\n" +
                "- Review your treatment history\n" +
                "- Contact your healthcare provider for urgent questions\n\n" +
                "⚠️ *This chatbot is for informational purposes only and does not replace professional medical advice.*";
    }
}
