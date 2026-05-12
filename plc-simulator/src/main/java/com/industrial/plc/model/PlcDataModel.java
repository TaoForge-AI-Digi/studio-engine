package com.industrial.plc.model;

import lombok.Data;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Data
@Component
public class PlcDataModel {
    
    private final Map<Integer, Register> holdingRegisters = new ConcurrentHashMap<>();
    private final Map<Integer, Register> inputRegisters = new ConcurrentHashMap<>();
    private final Map<Integer, Register> coils = new ConcurrentHashMap<>();
    private final Map<Integer, Register> discreteInputs = new ConcurrentHashMap<>();
    
    public void addHoldingRegister(Register register) {
        holdingRegisters.put(register.getAddress(), register);
    }
    
    public void addInputRegister(Register register) {
        inputRegisters.put(register.getAddress(), register);
    }
    
    public void addCoil(Register coil) {
        coils.put(coil.getAddress(), coil);
    }
    
    public void addDiscreteInput(Register discreteInput) {
        discreteInputs.put(discreteInput.getAddress(), discreteInput);
    }
    
    public Register getHoldingRegister(int address) {
        return holdingRegisters.get(address);
    }
    
    public Register getInputRegister(int address) {
        return inputRegisters.get(address);
    }
    
    public Register getCoil(int address) {
        return coils.get(address);
    }
    
    public Register getDiscreteInput(int address) {
        return discreteInputs.get(address);
    }
    
    public Register getRegister(Register.RegisterType type, int address) {
        return switch (type) {
            case HOLDING_REGISTER -> holdingRegisters.get(address);
            case INPUT_REGISTER -> inputRegisters.get(address);
            case COIL -> coils.get(address);
            case DISCRETE_INPUT -> discreteInputs.get(address);
        };
    }
    
    public void setValue(Register.RegisterType type, int address, double value) {
        Register register = getRegister(type, address);
        if (register != null) {
            register.setValue(value);
        }
    }
    
    public Map<Integer, Register> getAllHoldingRegisters() {
        return holdingRegisters;
    }
    
    public Map<Integer, Register> getAllInputRegisters() {
        return inputRegisters;
    }
    
    public Map<Integer, Register> getAllCoils() {
        return coils;
    }
    
    public Map<Integer, Register> getAllDiscreteInputs() {
        return discreteInputs;
    }
}
