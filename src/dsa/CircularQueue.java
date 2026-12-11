/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dsa;
import model.patient;
import java.util.ArrayList;
import java.util.List;
/**
 *
 * @author huzai
 */
public class CircularQueue {

    private patient[] queue;
    private int front;
    private int rear;
    private int size;
    private int capacity;

    public CircularQueue(int capacity) {
        this.capacity = capacity;
        this.queue = new patient[capacity];
        this.front = 0;
        this.rear = -1;
        this.size = 0;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public boolean isFull() {
        return size == capacity;
    }

    public int getSize() {
        return size;
    }

    // Add patient to rear (Circular wrap-around)
    public boolean enqueue(patient patient) {
        if (isFull()) {
            return false;
        }
        rear = (rear + 1) % capacity;
        queue[rear] = patient;
        size++;
        return true;
    }

    // Remove patient from front
    public patient dequeue() {
        if (isEmpty()) {
            return null;
        }
        patient removed = queue[front];
        queue[front] = null;
        front = (front + 1) % capacity;
        size--;
        return removed;
    }

    public patient peek() {
        if (isEmpty()) return null;
        return queue[front];
    }

    // Helper method for JTable display
    public List<patient> getAllPatients() {
        List<patient> list = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            int index = (front + i) % capacity;
            list.add(queue[index]);
        }
        return list;
    }
}

