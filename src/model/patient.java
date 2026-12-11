/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author huzai
 */
public class patient {
    
    private String token;
    private String name;
    private int age;
    private String symptoms;
    private String department;
    private boolean isEmergency;
    private int estWaitMinutes;

    public patient(String token, String name, int age, String symptoms, String department, boolean isEmergency) {
        this.token = token;
        this.name = name;
        this.age = age;
        this.symptoms = symptoms;
        this.department = department;
        this.isEmergency = isEmergency;
    }

    // Getters & Setters
    public String getToken() { return token; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public String getSymptoms() { return symptoms; }
    public String getDepartment() { return department; }
    public boolean isEmergency() { return isEmergency; }
    public int getEstWaitMinutes() { return estWaitMinutes; }
    public void setEstWaitMinutes(int estWaitMinutes) { this.estWaitMinutes = estWaitMinutes; }

    @Override
    public String toString() {
        return token + " - " + name + " (" + department + ") [" + (isEmergency ? "EMERGENCY" : "NORMAL") + "]";
    }
}

