package in.grove.privatefolio;

import java.time.*;

class Test {
  public static void main(String[] args) {
    Book b = new Book();
    b.today = LocalDate.of(2026, 1, 1);
    b.load("Name,Invested,Current Value,Monthly SIP,Date\nFund,100000,113000,5000,2025-01-01");
    assert Math.abs(b.xirr() - 13) < 1e-8;
    assert Math.abs(
            b.project(.13, 1) - (113000 * 1.13 + 5000 * .13 / (Math.pow(1.13, 1. / 12) - 1)))
        < .001;
    b.load("Name,Invested,Current Value\nSavings,\"50,000\",52000");
    assert b.cost == 150000 && b.value == 165000 && Double.isNaN(b.xirr());
    try {
      b.add("X", "-1", "0", "", "");
      throw new AssertionError();
    } catch (IllegalArgumentException ok) {
    }
    assert java.util.Arrays.stream(Book.weights).sum() == 100;
    assert Book.transfer(100000, 1500000, 300000, 24) == 50000;
    assert Book.transfer(42000, 0, 0, 18) == 0;
    try {
      Book.transfer(1000, 5000, 6000, 24);
      throw new AssertionError();
    } catch (IllegalArgumentException ok) {
    }
    System.out.println("Tests passed");
  }
}
