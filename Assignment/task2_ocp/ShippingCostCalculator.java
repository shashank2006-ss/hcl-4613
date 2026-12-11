package task2_ocp;


public class ShippingCostCalculator {
    public double calculate(String shippingType, double orderTotal) {
        if ("STANDARD".equals(shippingType)) {
            return 5.00;
        } else if ("EXPRESS".equals(shippingType)) {
            return 12.00;
        } else if ("FREE".equals(shippingType)) {
            return orderTotal >= 50.00 ? 0.00 : 5.00;
        }
        throw new IllegalArgumentException("Unknown shipping type: " + shippingType);
    }

    public static void main(String[] args) {
        ShippingCostCalculator calculator = new ShippingCostCalculator();
        System.out.println(calculator.calculate("STANDARD", 30.00));
    }
}
