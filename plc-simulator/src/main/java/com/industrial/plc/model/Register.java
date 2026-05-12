package com.industrial.plc.model;

import lombok.Data;
import java.util.concurrent.atomic.AtomicReference;

@Data
public class Register {
    private final int address;
    private final String name;
    private final RegisterType type;
    private final boolean writable;
    private final SimulationType simulation;
    private final long intervalMs;
    private final double minValue;
    private final double maxValue;
    private final double step;
    private final double amplitude;
    private final double offset;
    
    private final AtomicReference<Double> currentValue = new AtomicReference<>(0.0);
    private volatile long lastUpdateTime = 0;
    private volatile boolean toggleState = false;
    
    public enum RegisterType {
        HOLDING_REGISTER(3),
        INPUT_REGISTER(4),
        COIL(1),
        DISCRETE_INPUT(2);
        
        private final int modbusFunctionCode;
        
        RegisterType(int modbusFunctionCode) {
            this.modbusFunctionCode = modbusFunctionCode;
        }
        
        public int getModbusFunctionCode() {
            return modbusFunctionCode;
        }
    }
    
    public enum SimulationType {
        FIXED,
        SINE,
        RANDOM,
        INCREMENT,
        TRIANGLE,
        TOGGLE
    }
    
    public Register(int address, String name, RegisterType type, boolean writable,
                    SimulationType simulation, long intervalMs, 
                    double initialValue, double minValue, double maxValue,
                    double step, double amplitude, double offset) {
        this.address = address;
        this.name = name;
        this.type = type;
        this.writable = writable;
        this.simulation = simulation;
        this.intervalMs = intervalMs;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.step = step;
        this.amplitude = amplitude;
        this.offset = offset;
        this.currentValue.set(initialValue);
        this.lastUpdateTime = System.currentTimeMillis();
    }
    
    public void updateValue(double newValue) {
        double clamped = Math.max(minValue, Math.min(maxValue, newValue));
        currentValue.set(clamped);
        lastUpdateTime = System.currentTimeMillis();
    }
    
    public void setValue(double value) {
        currentValue.set(Math.max(minValue, Math.min(maxValue, value)));
        lastUpdateTime = System.currentTimeMillis();
    }
    
    public double getValue() {
        return currentValue.get();
    }
    
    public int getIntValue() {
        return (int) Math.round(currentValue.get());
    }
    
    public boolean getBoolValue() {
        return currentValue.get() != 0;
    }
    
    public short getShortValue() {
        return (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, currentValue.get()));
    }
    
    public long getLastUpdateTime() {
        return lastUpdateTime;
    }
}
