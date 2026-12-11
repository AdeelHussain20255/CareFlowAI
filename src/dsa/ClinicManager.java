/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dsa;

/**
 *
 * @author huzai
 */
import ai.SymptomAnalyzer;
import ai.SymptomAnalyzer.TriageResult;
import model.patient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class ClinicManager {


    private static final int QUEUE_CAPACITY = 50;
    private static final int AVG_CONSULTATION_MINS = 10;

    private final Map<String, CircularQueue> emergencyQueues;
    private final Map<String, CircularQueue> normalQueues;
    private final Map<String, Integer> tokenCounters;
    private final Map<String, patient> patientLookupMap; // O(1) Token Search
    private final SymptomAnalyzer analyzer;

    private int totalServedCount = 0;

    public ClinicManager() {
        emergencyQueues = new HashMap<>();
        normalQueues = new HashMap<>();
        tokenCounters = new HashMap<>();
        patientLookupMap = new HashMap<>();
        analyzer = new SymptomAnalyzer();

        String[] departments = {"Cardiology", "Orthopedics", "ENT", "General"};
        for (String dept : departments) {
            emergencyQueues.put(dept, new CircularQueue(QUEUE_CAPACITY));
            normalQueues.put(dept, new CircularQueue(QUEUE_CAPACITY));
            tokenCounters.put(dept, 100);
        }
    }

    // Register patient using AI Triage and add to appropriate CircularQueue
    public patient registerPatient(String name, int age, String symptoms) {
        TriageResult result = analyzer.analyze(symptoms);
        String dept = result.department;
        boolean isEmergency = result.isEmergency;

        // Generate Department Token (e.g., C-101, O-102, E-101, G-101)
        int nextNum = tokenCounters.get(dept) + 1;
        tokenCounters.put(dept, nextNum);
        String prefix = dept.substring(0, 1).toUpperCase();
        String token = prefix + "-" + nextNum;

        patient patient = new patient(token, name, age, symptoms, dept, isEmergency);

        CircularQueue targetQueue = isEmergency ? emergencyQueues.get(dept) : normalQueues.get(dept);

        // Calculate patients ahead before enqueueing
        int patientsAhead = isEmergency
                ? emergencyQueues.get(dept).getSize()
                : emergencyQueues.get(dept).getSize() + normalQueues.get(dept).getSize();

        patient.setEstWaitMinutes(patientsAhead * AVG_CONSULTATION_MINS);

        boolean added = targetQueue.enqueue(patient);
        if (!added) {
            return null; // Queue Overflow
        }

        patientLookupMap.put(token.toUpperCase(), patient);
        return patient;
    }

    // Dequeue next patient (Emergency queue always gets priority over Normal queue)
    public patient callNextPatient(String department) {
        if (!emergencyQueues.containsKey(department)) {
            return null;
        }

        CircularQueue eQueue = emergencyQueues.get(department);
        CircularQueue nQueue = normalQueues.get(department);

        patient nextPatient = !eQueue.isEmpty() ? eQueue.dequeue() : nQueue.dequeue();

        if (nextPatient != null) {
            patientLookupMap.remove(nextPatient.getToken().toUpperCase());
            totalServedCount++;
        }
        return nextPatient;
    }

    // Call next patient across ALL departments (checks Emergency queues first)
    public patient callNextGlobal() {
        String[] departments = {"Cardiology", "Orthopedics", "ENT", "General"};
        for (String dept : departments) {
            if (!emergencyQueues.get(dept).isEmpty()) {
                return callNextPatient(dept);
            }
        }
        for (String dept : departments) {
            if (!normalQueues.get(dept).isEmpty()) {
                return callNextPatient(dept);
            }
        }
        return null;
    }

    // O(1) Token Search using HashMap
    public patient searchByToken(String token) {
        if (token == null) return null;
        return patientLookupMap.get(token.trim().toUpperCase());
    }

    // Preview AI suggestion live while user types in UI
    public TriageResult previewTriage(String symptoms) {
        return analyzer.analyze(symptoms);
    }

    // Get queue list for JTable display ("All" or specific department)
    public List<patient> getQueueSnapshot(String filterDept) {
        List<patient> list = new ArrayList<>();
        String[] departments = {"Cardiology", "Orthopedics", "ENT", "General"};

        for (String dept : departments) {
            if (filterDept.equalsIgnoreCase("All") || filterDept.equalsIgnoreCase(dept)) {
                list.addAll(emergencyQueues.get(dept).getAllPatients());
                list.addAll(normalQueues.get(dept).getAllPatients());
            }
        }
        return list;
    }

    // Stats helpers for top dashboard cards
    public int getTotalWaitingCount() {
        return patientLookupMap.size();
    }

    public int getDepartmentWaitingCount(String dept) {
        if (!emergencyQueues.containsKey(dept)) return 0;
        return emergencyQueues.get(dept).getSize() + normalQueues.get(dept).getSize();
    }

    public int getEmergencyWaitingCount() {
        int count = 0;
        for (CircularQueue q : emergencyQueues.values()) {
            count += q.getSize();
        }
        return count;
    }

    public int getTotalServedCount() {
        return totalServedCount;
    }
}

