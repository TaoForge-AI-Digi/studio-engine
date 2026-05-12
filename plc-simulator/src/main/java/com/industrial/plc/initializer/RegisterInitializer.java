package com.industrial.plc.initializer;

import com.industrial.plc.config.PlcConfig;
import com.industrial.plc.model.PlcDataModel;
import com.industrial.plc.model.Register;
import com.industrial.plc.model.Register.RegisterType;
import com.industrial.plc.model.Register.SimulationType;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterInitializer {
    
    private final PlcConfig config;
    private final PlcDataModel dataModel;
    
    @PostConstruct
    public void initialize() {
        log.info("========================================");
        log.info("开始初始化PLC寄存器配置...");
        
        // 直接创建默认寄存器配置
        createDefaultRegisters();
        
        log.info("========================================");
        log.info("PLC寄存器初始化完成:");
        log.info("  保持寄存器: {} 个", dataModel.getAllHoldingRegisters().size());
        log.info("  输入寄存器: {} 个", dataModel.getAllInputRegisters().size());
        log.info("  线圈: {} 个", dataModel.getAllCoils().size());
        log.info("  离散输入: {} 个", dataModel.getAllDiscreteInputs().size());
        log.info("========================================");
    }
    
    private void createDefaultRegisters() {
        // ========== 保持寄存器 (Holding Registers - FC03) ==========
        
        // 温度传感器1 - 正弦波仿真
        createHoldingRegister(0, "Temperature_1", SimulationType.SINE, 
            25.0, -50.0, 150.0, 1000, 0, 20.0, 0);
        
        // 温度传感器2 - 随机仿真
        createHoldingRegister(2, "Temperature_2", SimulationType.RANDOM, 
            30.0, 0.0, 100.0, 500, 0, 5.0, 0);
        
        // 压力传感器 - 正弦波仿真
        createHoldingRegister(4, "Pressure", SimulationType.SINE, 
            101.325, 50.0, 200.0, 2000, 0, 15.0, 101.325);
        
        // 流量计 - 三角波仿真
        createHoldingRegister(6, "Flow_Rate", SimulationType.TRIANGLE, 
            50.0, 0.0, 100.0, 3000, 0, 0, 50);
        
        // 湿度传感器 - 随机仿真
        createHoldingRegister(8, "Humidity", SimulationType.RANDOM, 
            60.0, 0.0, 100.0, 1000, 0, 0, 0);
        
        // 功率计 - 递增仿真
        createHoldingRegister(10, "Power_KW", SimulationType.INCREMENT, 
            0.0, 0.0, 1000.0, 100, 0, 0.5, 0);
        
        // 计数器A - 递增仿真
        createHoldingRegister(12, "Counter_A", SimulationType.INCREMENT, 
            0, 0, 10000, 1000, 0, 1, 0);
        
        // 计数器B - 递增仿真
        createHoldingRegister(14, "Counter_B", SimulationType.INCREMENT, 
            1000, 0, 10000, 500, 0, 5, 0);
        
        // 电机转速 (RPM)
        createHoldingRegister(16, "Motor_Speed", SimulationType.SINE, 
            1500, 0, 3000, 500, 0, 100, 1500);
        
        // 目标温度设定值 (可写)
        createWritableHoldingRegister(18, "Setpoint_Temp", 25.0, 0.0, 100.0);
        
        // 设定压力值 (可写)
        createWritableHoldingRegister(20, "Setpoint_Pressure", 100.0, 50.0, 200.0);
        
        // ========== 输入寄存器 (Input Registers - FC04) ==========
        
        createInputRegister(0, "AI_Temperature", SimulationType.SINE, 
            250, -500, 1500, 1000, 0, 20, 250);
        
        createInputRegister(1, "AI_Pressure", SimulationType.RANDOM, 
            1013, 0, 2000, 500, 0, 50, 1000);
        
        createInputRegister(2, "AI_Flow", SimulationType.SINE, 
            500, 0, 1000, 2000, 0, 100, 500);
        
        createInputRegister(3, "AI_Level", SimulationType.TRIANGLE, 
            500, 0, 1000, 5000, 0, 0, 500);
        
        createInputRegister(4, "AI_Speed", SimulationType.RANDOM, 
            1500, 0, 3000, 1000, 0, 50, 1500);
        
        // ========== 线圈 (Coils - FC01/05/15) ==========
        
        createCoil(0, "Motor_Start", SimulationType.FIXED, 0);
        createCoil(1, "Motor_Run", SimulationType.FIXED, 1);
        createCoil(2, "Valve_Open", SimulationType.TOGGLE, 0);
        createCoil(3, "Alarm_Reset", SimulationType.FIXED, 0);
        createCoil(4, "Auto_Mode", SimulationType.FIXED, 1);
        createCoil(5, "Emergency_Stop", SimulationType.FIXED, 0);
        createCoil(6, "Pump_Enable", SimulationType.TOGGLE, 1);
        createCoil(7, "Heater_On", SimulationType.TOGGLE, 0);
        
        // ========== 离散输入 (Discrete Inputs - FC02) ==========
        
        createDiscreteInput(0, "LS_Level_High", SimulationType.SINE, 0, 5000);
        createDiscreteInput(1, "LS_Level_Low", SimulationType.SINE, 1, 5000);
        createDiscreteInput(2, "PS_Pressure_High", SimulationType.RANDOM, 0, 3000);
        createDiscreteInput(3, "PS_Pressure_Low", SimulationType.RANDOM, 0, 3000);
        createDiscreteInput(4, "Emergency_Stop", SimulationType.FIXED, 0, 0);
        createDiscreteInput(5, "Motor_Overload", SimulationType.RANDOM, 0, 10000);
        createDiscreteInput(6, "Door_Open", SimulationType.FIXED, 0, 0);
        
        log.info("所有寄存器创建完成");
    }
    
    private void createHoldingRegister(int address, String name, SimulationType simulation,
                                       double initial, double min, double max,
                                       long interval, double step, double amplitude, double offset) {
        Register register = new Register(
            address, name, RegisterType.HOLDING_REGISTER, false,
            simulation, interval, initial, min, max, step, amplitude, offset
        );
        dataModel.addHoldingRegister(register);
        log.info("  [HR{:04d}] {} = {} (仿真: {}, 范围: {}~{})", 
                 address, name, initial, simulation, min, max);
    }
    
    private void createWritableHoldingRegister(int address, String name, 
                                                double initial, double min, double max) {
        Register register = new Register(
            address, name, RegisterType.HOLDING_REGISTER, true,
            SimulationType.FIXED, 0, initial, min, max, 1, 1, 0
        );
        dataModel.addHoldingRegister(register);
        log.info("  [HR{:04d}] {} = {} (可写, 范围: {}~{})", 
                 address, name, initial, min, max);
    }
    
    private void createInputRegister(int address, String name, SimulationType simulation,
                                     int initial, int min, int max,
                                     long interval, int step, int amplitude, int offset) {
        Register register = new Register(
            address, name, RegisterType.INPUT_REGISTER, false,
            simulation, interval, initial, min, max, step, amplitude, offset
        );
        dataModel.addInputRegister(register);
        log.info("  [IR{:04d}] {} = {} (仿真: {}, 范围: {}~{})", 
                 address, name, initial, simulation, min, max);
    }
    
    private void createCoil(int address, String name, SimulationType simulation, int initialValue) {
        Register register = new Register(
            address, name, RegisterType.COIL, true,
            simulation, simulation == SimulationType.TOGGLE ? 2000 : 0, 
            initialValue, 0, 1, 1, 1, 0
        );
        dataModel.addCoil(register);
        log.info("  [CO{:04d}] {} = {}", address, name, initialValue == 1 ? "ON" : "OFF");
    }
    
    private void createDiscreteInput(int address, String name, SimulationType simulation, 
                                      int initialValue, long interval) {
        Register register = new Register(
            address, name, RegisterType.DISCRETE_INPUT, false,
            simulation, interval > 0 ? interval : 1000, 
            initialValue, 0, 1, 1, 1, 0
        );
        dataModel.addDiscreteInput(register);
        log.info("  [DI{:04d}] {} = {}", address, name, initialValue == 1 ? "ON" : "OFF");
    }
}
