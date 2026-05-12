package com.industrial.plc.engine;

import com.industrial.plc.model.Register;
import com.industrial.plc.model.PlcDataModel;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class SimulationEngine {
    
    private final PlcDataModel dataModel;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);
    private final Map<Integer, ScheduledFuture<?>> activeTasks = new ConcurrentHashMap<>();
    private final Random random = new Random();
    
    @PostConstruct
    public void init() {
        log.info("初始化仿真引擎...");
        
        // 为所有寄存器启动仿真任务
        startSimulationForAllRegisters();
        
        log.info("仿真引擎初始化完成，共 {} 个寄存器正在仿真", activeTasks.size());
    }
    
    @PreDestroy
    public void shutdown() {
        log.info("关闭仿真引擎...");
        activeTasks.values().forEach(task -> task.cancel(true));
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("仿真引擎已关闭");
    }
    
    private void startSimulationForAllRegisters() {
        for (Register register : dataModel.getAllHoldingRegisters().values()) {
            startSimulationTask(register);
        }
        for (Register register : dataModel.getAllInputRegisters().values()) {
            startSimulationTask(register);
        }
        for (Register register : dataModel.getAllCoils().values()) {
            startSimulationTask(register);
        }
        for (Register register : dataModel.getAllDiscreteInputs().values()) {
            startSimulationTask(register);
        }
    }
    
    public void startSimulationTask(Register register) {
        if (register.getSimulation() == Register.SimulationType.FIXED) {
            return;
        }
        
        int taskId = register.getType().ordinal() * 10000 + register.getAddress();
        
        ScheduledFuture<?> existingTask = activeTasks.get(taskId);
        if (existingTask != null) {
            existingTask.cancel(true);
        }
        
        ScheduledFuture<?> task = scheduler.scheduleAtFixedRate(
            () -> simulateValue(register),
            0,
            register.getIntervalMs(),
            TimeUnit.MILLISECONDS
        );
        
        activeTasks.put(taskId, task);
        log.debug("为寄存器 [{}] 启动仿真任务: {} (间隔 {}ms)", 
                  register.getName(), register.getSimulation(), register.getIntervalMs());
    }
    
    public void stopSimulationTask(Register register) {
        int taskId = register.getType().ordinal() * 10000 + register.getAddress();
        ScheduledFuture<?> task = activeTasks.remove(taskId);
        if (task != null) {
            task.cancel(true);
            log.debug("停止寄存器 [{}] 的仿真任务", register.getName());
        }
    }
    
    public void updateSimulationInterval(Register register, long newInterval) {
        stopSimulationTask(register);
        register = new Register(
            register.getAddress(), register.getName(), register.getType(),
            register.isWritable(), register.getSimulation(), newInterval,
            register.getValue(), register.getMinValue(), register.getMaxValue(),
            register.getStep(), register.getAmplitude(), register.getOffset()
        );
        startSimulationTask(register);
    }
    
    private void simulateValue(Register register) {
        try {
            double newValue = calculateNextValue(register);
            register.updateValue(newValue);
            
            log.trace("寄存器 [{}] 值更新: {}", register.getName(), newValue);
        } catch (Exception e) {
            log.error("仿真值计算失败 [{}]: {}", register.getName(), e.getMessage());
        }
    }
    
    private double calculateNextValue(Register register) {
        double current = register.getValue();
        long elapsed = System.currentTimeMillis() - register.getLastUpdateTime();
        double timeSeconds = elapsed / 1000.0;
        
        return switch (register.getSimulation()) {
            case FIXED -> register.getValue();
            
            case SINE -> calculateSineValue(register, timeSeconds);
            
            case RANDOM -> calculateRandomValue(register);
            
            case INCREMENT -> calculateIncrementValue(register);
            
            case TRIANGLE -> calculateTriangleValue(register, timeSeconds);
            
            case TOGGLE -> calculateToggleValue(register);
        };
    }
    
    private double calculateSineValue(Register register, double timeSeconds) {
        double normalized = (timeSeconds % (2 * Math.PI)) / (2 * Math.PI);
        double sineValue = Math.sin(normalized * 2 * Math.PI);
        double amplitude = register.getAmplitude();
        double offset = register.getOffset();
        double midpoint = (register.getMaxValue() + register.getMinValue()) / 2.0;
        return midpoint + sineValue * amplitude + offset;
    }
    
    private double calculateRandomValue(Register register) {
        double range = register.getMaxValue() - register.getMinValue();
        double noise = (random.nextDouble() - 0.5) * range * 0.1;
        double target = (register.getMaxValue() + register.getMinValue()) / 2.0;
        double newValue = target + noise + (random.nextDouble() - 0.5) * range * 0.3;
        return Math.max(register.getMinValue(), Math.min(register.getMaxValue(), newValue));
    }
    
    private double calculateIncrementValue(Register register) {
        double currentVal = register.getValue();
        double newValue = currentVal + register.getStep();
        if (newValue > register.getMaxValue()) {
            newValue = register.getMinValue();
        }
        return newValue;
    }
    
    private double calculateTriangleValue(Register register, double timeSeconds) {
        double period = register.getIntervalMs() * 10.0 / 1000.0;
        double normalized = (timeSeconds % period) / period;
        double range = register.getMaxValue() - register.getMinValue();
        if (normalized < 0.5) {
            return register.getMinValue() + normalized * 2 * range;
        } else {
            return register.getMaxValue() - (normalized - 0.5) * 2 * range;
        }
    }
    
    private double calculateToggleValue(Register register) {
        register.setToggleState(!register.isToggleState());
        return register.isToggleState() ? 1.0 : 0.0;
    }
    
    public void setSimulationType(Register register, Register.SimulationType simulationType) {
        register = new Register(
            register.getAddress(), register.getName(), register.getType(),
            register.isWritable(), simulationType, register.getIntervalMs(),
            register.getValue(), register.getMinValue(), register.getMaxValue(),
            register.getStep(), register.getAmplitude(), register.getOffset()
        );
        startSimulationTask(register);
    }
}
