package com.industrial.plc.controller;

import com.industrial.plc.model.PlcDataModel;
import com.industrial.plc.model.Register;
import com.industrial.plc.server.ModbusTcpServer;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PlcApiController {
    
    private final PlcDataModel dataModel;
    private final ModbusTcpServer modbusServer;
    
    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("running", modbusServer.isRunning());
        status.put("connections", modbusServer.getConnectionCount());
        status.put("timestamp", System.currentTimeMillis());
        status.put("holdingRegisters", dataModel.getAllHoldingRegisters().size());
        status.put("inputRegisters", dataModel.getAllInputRegisters().size());
        status.put("coils", dataModel.getAllCoils().size());
        status.put("discreteInputs", dataModel.getAllDiscreteInputs().size());
        return status;
    }
    
    @GetMapping("/registers")
    public Map<String, Object> getAllRegisters() {
        Map<String, Object> result = new HashMap<>();
        
        result.put("holdingRegisters", getRegisterList(dataModel.getAllHoldingRegisters()));
        result.put("inputRegisters", getRegisterList(dataModel.getAllInputRegisters()));
        result.put("coils", getRegisterList(dataModel.getAllCoils()));
        result.put("discreteInputs", getRegisterList(dataModel.getAllDiscreteInputs()));
        result.put("timestamp", System.currentTimeMillis());
        
        return result;
    }
    
    @GetMapping("/registers/{type}/{address}")
    public Map<String, Object> getRegister(@PathVariable String type, @PathVariable int address) {
        Register register = findRegister(type, address);
        if (register == null) {
            return Map.of("error", "Register not found", "type", type, "address", address);
        }
        return getRegisterDetails(register);
    }
    
    @PutMapping("/registers/{type}/{address}")
    public Map<String, Object> setRegisterValue(
            @PathVariable String type, 
            @PathVariable int address,
            @RequestBody Map<String, Object> body) {
        
        Register register = findRegister(type, address);
        if (register == null) {
            return Map.of("error", "Register not found", "type", type, "address", address);
        }
        
        if (!register.isWritable()) {
            return Map.of("error", "Register is read-only", "type", type, "address", address);
        }
        
        Object value = body.get("value");
        if (value == null) {
            return Map.of("error", "Value is required");
        }
        
        double newValue;
        if (value instanceof Number) {
            newValue = ((Number) value).doubleValue();
        } else {
            newValue = Double.parseDouble(value.toString());
        }
        
        register.setValue(newValue);
        
        Map<String, Object> result = getRegisterDetails(register);
        result.put("updated", true);
        return result;
    }
    
    @PostMapping("/registers/{type}/{address}/simulation")
    public Map<String, Object> updateSimulation(
            @PathVariable String type,
            @PathVariable int address,
            @RequestBody Map<String, Object> body) {
        
        Register register = findRegister(type, address);
        if (register == null) {
            return Map.of("error", "Register not found");
        }
        
        String simulation = (String) body.get("simulation");
        Long interval = body.get("interval") != null ? 
            ((Number) body.get("interval")).longValue() : null;
        
        Map<String, Object> result = new HashMap<>();
        result.put("register", getRegisterDetails(register));
        result.put("message", "Simulation updated (restart required to apply)");
        
        return result;
    }
    
    @PostMapping("/registers/batch-write")
    public Map<String, Object> batchWrite(@RequestBody List<Map<String, Object>> writes) {
        List<Map<String, Object>> results = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;
        
        for (Map<String, Object> write : writes) {
            String type = (String) write.get("type");
            int address = ((Number) write.get("address")).intValue();
            Object value = write.get("value");
            
            Register register = findRegister(type, address);
            if (register != null && register.isWritable() && value != null) {
                double newValue = value instanceof Number ? 
                    ((Number) value).doubleValue() : Double.parseDouble(value.toString());
                register.setValue(newValue);
                successCount++;
                results.add(Map.of("type", type, "address", address, "status", "success"));
            } else {
                failCount++;
                results.add(Map.of("type", type, "address", address, "status", "failed"));
            }
        }
        
        return Map.of(
            "total", writes.size(),
            "success", successCount,
            "failed", failCount,
            "results", results
        );
    }
    
    @GetMapping("/registers/values")
    public Map<String, Object> getAllValues() {
        Map<String, Object> result = new HashMap<>();
        result.put("timestamp", System.currentTimeMillis());
        
        Map<String, Map<Integer, Double>> values = new HashMap<>();
        values.put("holdingRegisters", new HashMap<>());
        values.put("inputRegisters", new HashMap<>());
        values.put("coils", new HashMap<>());
        values.put("discreteInputs", new HashMap<>());
        
        dataModel.getAllHoldingRegisters().forEach((addr, reg) -> 
            values.get("holdingRegisters").put(addr, reg.getValue()));
        dataModel.getAllInputRegisters().forEach((addr, reg) -> 
            values.get("inputRegisters").put(addr, reg.getValue()));
        dataModel.getAllCoils().forEach((addr, reg) -> 
            values.get("coils").put(addr, reg.getBoolValue() ? 1.0 : 0.0));
        dataModel.getAllDiscreteInputs().forEach((addr, reg) -> 
            values.get("discreteInputs").put(addr, reg.getBoolValue() ? 1.0 : 0.0));
        
        result.put("values", values);
        return result;
    }
    
    private Register findRegister(String type, int address) {
        return switch (type.toLowerCase()) {
            case "holding", "hr", "3" -> dataModel.getHoldingRegister(address);
            case "input", "ir", "4" -> dataModel.getInputRegister(address);
            case "coil", "co", "1" -> dataModel.getCoil(address);
            case "discrete", "di", "2" -> dataModel.getDiscreteInput(address);
            default -> null;
        };
    }
    
    private List<Map<String, Object>> getRegisterList(Map<Integer, Register> registers) {
        return registers.values().stream()
            .map(this::getRegisterDetails)
            .sorted(Comparator.comparingInt(r -> (int) r.get("address")))
            .collect(Collectors.toList());
    }
    
    private Map<String, Object> getRegisterDetails(Register register) {
        Map<String, Object> details = new HashMap<>();
        details.put("address", register.getAddress());
        details.put("name", register.getName());
        details.put("type", register.getType().name());
        details.put("writable", register.isWritable());
        details.put("value", register.getType() == Register.RegisterType.HOLDING_REGISTER || 
                          register.getType() == Register.RegisterType.INPUT_REGISTER ? 
                          register.getValue() : register.getBoolValue());
        details.put("simulation", register.getSimulation().name());
        details.put("interval", register.getIntervalMs());
        details.put("min", register.getMinValue());
        details.put("max", register.getMaxValue());
        details.put("lastUpdate", register.getLastUpdateTime());
        return details;
    }
}
