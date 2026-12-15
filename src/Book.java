package in.grove.privatefolio;

import java.io.*;
import java.time.LocalDate;
import java.util.*;

class Book {
  static final int[] weights = {30, 25, 15, 10, 10, 5, 5};

  static double transfer(double m, double f, double k, int n) {
    if (m < 0 || k < 0 || k > f || m + f - k <= 0 || n <= 0) throw new IllegalArgumentException();
    return (f - k) / n;
  }

  static class Lot {
    String name, date;
    double cost, value, sip, t;
  }

  ArrayList<Lot> rows = new ArrayList<>();
  double cost, value, sip;
  boolean dated = true;
  LocalDate today = LocalDate.now();

  static double amount(String s) {
    s = s.replace("₹", "").trim();
    if (!s.matches("(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{2,3})*,[0-9]{3})(?:[.][0-9]+)?"))
      throw new IllegalArgumentException();
    double x = Double.parseDouble(s.replace(",", ""));
    if (x > 1e13) throw new IllegalArgumentException();
    return x;
  }

  void add(String name, String c, String v, String s, String d) {
    Lot r = new Lot();
    r.name = name.trim();
    r.cost = amount(c);
    r.value = amount(v);
    r.sip = s.isEmpty() ? 0 : amount(s);
    r.date = d;
    if (r.cost <= 0 || r.name.isEmpty() || r.name.length() > 150 || rows.size() >= 1500)
      throw new IllegalArgumentException();
    if (d.isEmpty()) dated = false;
    else {
      LocalDate day = LocalDate.parse(d);
      if (day.isAfter(today) || day.getYear() < 1900) throw new IllegalArgumentException();
      r.t = (today.toEpochDay() - day.toEpochDay()) / 365.;
    }
    rows.add(r);
    cost += r.cost;
    value += r.value;
    sip += r.sip;
  }

  static List<String> split(String line) {
    List<String> a = new ArrayList<>();
    StringBuilder s = new StringBuilder();
    boolean q = false;
    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (c == '"') {
        if (q && i + 1 < line.length() && line.charAt(i + 1) == '"') {
          s.append(c);
          i++;
        } else q = !q;
      } else if (c == ',' && !q) {
        a.add(s.toString().trim());
        s.setLength(0);
      } else s.append(c);
    }
    if (q) throw new IllegalArgumentException();
    a.add(s.toString().trim());
    return a;
  }

  static int col(List<String> h, String keys) {
    for (int i = 0; i < h.size(); i++)
      if (h.get(i).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "").matches(keys)) return i;
    return -1;
  }

  void load(String raw) {
    String[] lines = raw.split("\r?\n");
    List<String> h = split(lines[0]);
    int n = col(h, "name|stockname|scheme|schemename|fund|fundname|stock|symbol"),
        c = col(h, "invested|investedamount|investedvalue|cost|totalinvestment"),
        v = col(h, "currentvalue|value|marketvalue|presentvalue"),
        s = col(h, "monthlysip|sip|sipamount"),
        d = col(h, "date|investmentdate|contributiondate");
    int before = rows.size();
    for (int i = 1; i < lines.length; i++)
      if (!lines[i].trim().isEmpty()) {
        List<String> a = split(lines[i]);
        if (a.get(n).equalsIgnoreCase("total")) throw new IllegalArgumentException();
        add(a.get(n), a.get(c), a.get(v), s < 0 ? "" : a.get(s), d < 0 ? "" : a.get(d));
      }
    if (before == rows.size()) throw new IllegalArgumentException();
  }

  double fv(double rate) {
    double x = 0;
    for (Lot r : rows) x += r.cost * Math.pow(1 + rate, r.t);
    return x;
  }

  double xirr() {
    double a = -.999999999, b = 1000;
    if (!dated || fv(a) >= value || fv(b) <= value) return Double.NaN;
    for (int i = 0; i < 85; i++) {
      double m = (a + b) / 2;
      if (fv(m) < value) a = m;
      else b = m;
    }
    return 100 * a;
  }

  double factor(double r, int y) {
    return (Math.pow(1 + r, y) - 1) / Math.expm1(Math.log1p(r) / 12);
  }

  double project(double r, int y) {
    return value * Math.pow(1 + r, y) + sip * factor(r, y);
  }
}
