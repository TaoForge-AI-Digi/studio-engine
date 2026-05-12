package com.industrial.node.common;

import com.industrial.annotation.MaxOutputVariables;
import com.industrial.annotation.NodeCategory;
import com.industrial.annotation.NodeName;
import com.industrial.annotation.NodeType;
import com.industrial.constant.FlowConstants;
import com.industrial.constant.FlowErrorMessages;
import com.industrial.context.FlowExecutionContext;
import com.industrial.model.FlowNode;
import com.industrial.node.FlowNodeExecutor;
import com.industrial.util.ExpressionEvaluator;
import com.industrial.util.TypeConvertUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@NodeType(FlowConstants.NODE_TYPE_CALCULATE)
@NodeName("计算节点")
@NodeCategory(tag = "common", name = "通用", icon = "")
@MaxOutputVariables(1)
public class CalculateNodeExecutor implements FlowNodeExecutor {

    @Override
    public void validateConfig(Map<String, Object> config) {
        if (config == null) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_NULL);
        }
        String condition = TypeConvertUtil.toString(config.get("condition"));
        if (condition == null || condition.isBlank()) {
            throw new IllegalArgumentException(FlowErrorMessages.CONFIG_MISSING_CONDITION);
        }
    }

    @Override
    public void execute(FlowExecutionContext context) throws Exception {
        FlowNode currentNode = context.findNodeBySeq(context.getCurrentNodeSeq());
        if (currentNode == null || currentNode.getConfig() == null) {
            throw new IllegalStateException(FlowErrorMessages.NODE_CONFIG_NOT_EXISTS);
        }

        Map<String, Object> resolvedConfig = context.resolveConfig(currentNode.getConfig());
        String expression = TypeConvertUtil.toString(resolvedConfig.get("condition"), "");
        int precision = TypeConvertUtil.toInt(resolvedConfig.get("precision"), -1);

        Object result = calculate(expression, precision, context);
        String outputVarName = getOutputVariableName(currentNode);

        context.putNodeOutputs(currentNode.getSeq(), new HashMap<>(Map.of(outputVarName, result)));
        log.info("计算节点执行: expression={}, precision={}, result={}", expression, precision, result);
    }

    private String getOutputVariableName(FlowNode node) {
        if (node.getOutputs() != null && !node.getOutputs().isEmpty()) {
            return node.getOutputs().keySet().iterator().next();
        }
        return "result";
    }

    private Object calculate(String expression, int precision, FlowExecutionContext context) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\$\\{([^}]+)\\}")
            .matcher(expression);
        StringBuffer resolvedExpr = new StringBuffer();
        while (matcher.find()) {
            String varRef = matcher.group(1);
            Object value = context.resolveReference("${" + varRef + "}");
            matcher.appendReplacement(resolvedExpr, value != null ? String.valueOf(value) : "0");
        }
        matcher.appendTail(resolvedExpr);

        BigDecimal result = evaluateExpression(resolvedExpr.toString());
        return applyPrecision(result, precision);
    }

    private BigDecimal evaluateExpression(String expr) {
        expr = expr.trim().replaceAll("\\s+", "");
        return parseExpression(expr);
    }

    private BigDecimal parseExpression(String expr) {
        int parenDepth = 0;
        int lastOpIndex = -1;
        char lastOp = 0;

        for (int i = expr.length() - 1; i >= 0; i--) {
            char c = expr.charAt(i);
            if (c == ')') parenDepth++;
            else if (c == '(') parenDepth--;
            else if (parenDepth == 0 && (c == '+' || c == '-') && i > 0) {
                lastOpIndex = i;
                lastOp = c;
                break;
            }
        }

        if (lastOpIndex > 0) {
            String left = expr.substring(0, lastOpIndex);
            String right = expr.substring(lastOpIndex + 1);
            BigDecimal leftVal = parseExpression(left);
            BigDecimal rightVal = parseTerm(right);
            return lastOp == '+' ? leftVal.add(rightVal) : leftVal.subtract(rightVal);
        }
        return parseTerm(expr);
    }

    private BigDecimal parseTerm(String expr) {
        int parenDepth = 0;
        int lastOpIndex = -1;
        char lastOp = 0;

        for (int i = expr.length() - 1; i >= 0; i--) {
            char c = expr.charAt(i);
            if (c == ')') parenDepth++;
            else if (c == '(') parenDepth--;
            else if (parenDepth == 0 && (c == '*' || c == '/') && i > 0) {
                lastOpIndex = i;
                lastOp = c;
                break;
            }
        }

        if (lastOpIndex > 0) {
            String left = expr.substring(0, lastOpIndex);
            String right = expr.substring(lastOpIndex + 1);
            BigDecimal leftVal = parseTerm(left);
            BigDecimal rightVal = parseFactor(right);
            if (lastOp == '*') {
                return leftVal.multiply(rightVal);
            } else {
                if (rightVal.compareTo(BigDecimal.ZERO) == 0) {
                    throw new ArithmeticException(FlowErrorMessages.DIVISION_BY_ZERO);
                }
                return leftVal.divide(rightVal, 10, RoundingMode.HALF_UP);
            }
        }
        return parseFactor(expr);
    }

    private BigDecimal parseFactor(String expr) {
        expr = expr.trim();
        if (expr.startsWith("(") && expr.endsWith(")")) {
            return parseExpression(expr.substring(1, expr.length() - 1));
        }
        if (expr.startsWith("-")) {
            return parseFactor(expr.substring(1)).negate();
        }
        try {
            return new BigDecimal(expr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(FlowErrorMessages.EXPRESSION_PARSE_ERROR + expr);
        }
    }

    private Object applyPrecision(BigDecimal value, int precision) {
        if (precision == -1) {
            if (value.scale() <= 0 || value.stripTrailingZeros().scale() <= 0) {
                return value.toBigInteger().intValue();
            }
            return value.doubleValue();
        }
        BigDecimal rounded = value.setScale(precision, RoundingMode.HALF_UP);
        return precision == 0 ? rounded.toBigInteger().intValue() : rounded.doubleValue();
    }
}
