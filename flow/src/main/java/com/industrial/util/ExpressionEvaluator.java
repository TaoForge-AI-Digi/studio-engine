package com.industrial.util;

import org.apache.commons.lang3.StringUtils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ExpressionEvaluator {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\$\\{([^}]+)\\}");
    private static final String UNRESOLVED_PLACEHOLDER = "__UNRESOLVED__";

    private ExpressionEvaluator() {
    }

    public static boolean evaluate(String expression, VariableResolver resolver) {
        if (StringUtils.isBlank(expression)) {
            return false;
        }

        String resolved = resolveExpression(expression.trim(), resolver);
        if (resolved.contains(UNRESOLVED_PLACEHOLDER)) {
            return false;
        }
        return evaluateExpression(resolved);
    }

    private static String resolveExpression(String expr, VariableResolver resolver) {
        Matcher matcher = VARIABLE_PATTERN.matcher(expr);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String varRef = matcher.group(1);
            Object value = resolver.resolve(varRef);
            if (value == null) {
                matcher.appendReplacement(sb, UNRESOLVED_PLACEHOLDER);
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(value)));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static boolean evaluateExpression(String expr) {
        expr = expr.trim();
        return switch (findOperator(expr)) {
            case "nand" -> evaluateNand(expr);
            case "nor" -> evaluateNor(expr);
            case "and" -> evaluateAll(expr, true);
            case "or" -> evaluateAll(expr, false);
            default -> evaluateComparison(expr);
        };
    }

    private static String findOperator(String expr) {
        String[] ops = {" nand ", " nor ", " and ", " or "};
        for (String op : ops) {
            if (expr.contains(op)) return op.trim();
        }
        return "";
    }

    private static boolean evaluateNand(String expr) {
        return !evaluateAll(expr, true);
    }

    private static boolean evaluateNor(String expr) {
        for (String part : expr.split(" nor ")) {
            if (evaluateExpression(part.trim())) {
                return false;
            }
        }
        return true;
    }

    private static boolean evaluateAll(String expr, boolean requireAllTrue) {
        for (String part : expr.split(" " + findOperator(expr) + " ")) {
            if (evaluateExpression(part.trim()) != requireAllTrue) {
                return !requireAllTrue;
            }
        }
        return requireAllTrue;
    }

    private static boolean evaluateComparison(String expr) {
        expr = expr.trim();
        String[] operators = {">=", "<=", "!=", "==", ">", "<"};

        for (String op : operators) {
            int idx = expr.indexOf(op);
            if (idx > 0) {
                String left = expr.substring(0, idx).trim();
                String right = expr.substring(idx + op.length()).trim();

                try {
                    double leftNum = parseNumber(left);
                    double rightNum = parseNumber(right);
                    return switch (op) {
                        case ">" -> leftNum > rightNum;
                        case "<" -> leftNum < rightNum;
                        case ">=" -> leftNum >= rightNum;
                        case "<=" -> leftNum <= rightNum;
                        case "==" -> leftNum == rightNum;
                        case "!=" -> leftNum != rightNum;
                        default -> false;
                    };
                } catch (NumberFormatException e) {
                    boolean stringEqual = left.equals(right);
                    return switch (op) {
                        case "==" -> stringEqual;
                        case "!=" -> !stringEqual;
                        default -> false;
                    };
                }
            }
        }

        if ("true".equalsIgnoreCase(expr)) return true;
        if ("false".equalsIgnoreCase(expr)) return false;
        return !expr.isEmpty() && !"null".equalsIgnoreCase(expr);
    }

    private static double parseNumber(String value) {
        if (value == null || value.trim().isEmpty()) return 0;
        return Double.parseDouble(value.trim());
    }

    @FunctionalInterface
    public interface VariableResolver {
        Object resolve(String varRef);
    }
}
