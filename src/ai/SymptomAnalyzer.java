package ai;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public class SymptomAnalyzer {

    // Result wrapper class to return both Department and Emergency flag
    public static class TriageResult {
        public final String department;
        public final boolean isEmergency;

        public TriageResult(String department, boolean isEmergency) {
            this.department = department;
            this.isEmergency = isEmergency;
        }
    }

    private final Map<String, List<String>> departmentKeywords;
    private final List<String> emergencyKeywords;

    public SymptomAnalyzer() {
        departmentKeywords = new HashMap<>();

        departmentKeywords.put("Cardiology", Arrays.asList(
            "chest", "heart", "heartbeat", "palpitation", "bp", "blood pressure", "breath", "breathing", "angina"
        ));

        departmentKeywords.put("Orthopedics", Arrays.asList(
            "bone", "fracture", "joint", "knee", "back", "backache", "spine", "sprain", "shoulder", "ankle"
        ));

        departmentKeywords.put("ENT", Arrays.asList(
            "ear", "throat", "nose", "sinus","hear", "hearing", "tonsil", "voice", "sore throat", "earache"
        ));

        departmentKeywords.put("General", Arrays.asList(
            "fever", "flu", "cold", "cough", "headache", "weakness", "vomiting", "stomach", "fatigue"
        ));

        // Critical keywords that trigger immediate Emergency Priority
        emergencyKeywords = Arrays.asList(
            "severe chest pain", "chest pain", "bleeding", "unconscious", "heart attack",
            "shortness of breath", "difficulty breathing", "fracture", "stroke", "critical"
        );
    }

    private boolean matchesWord(String text, String keyword) {
        return text.matches(".*\\b" + Pattern.quote(keyword) + "\\b.*");
    }

    public TriageResult analyze(String symptomsText) {
        if (symptomsText == null || symptomsText.trim().isEmpty()) {
            return new TriageResult("General", false);
        }

        String normalized = symptomsText.toLowerCase().trim();

        // 1. Emergency Check (Whole word match)
        boolean isEmergency = false;
        for (String emergencyWord : emergencyKeywords) {
            if (matchesWord(normalized, emergencyWord)) {
                isEmergency = true;
                break;
            }
        }

        // 2. Department Scoring (Whole word match)
        String bestDepartment = "General";
        int highestScore = 0;

        for (Map.Entry<String, List<String>> entry : departmentKeywords.entrySet()) {
            int score = 0;
            for (String keyword : entry.getValue()) {
                if (matchesWord(normalized, keyword)) {
                    score++;
                }
            }
            if (score > highestScore) {
                highestScore = score;
                bestDepartment = entry.getKey();
            }
        }

        return new TriageResult(bestDepartment, isEmergency);
    }
}