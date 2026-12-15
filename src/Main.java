package in.grove.privatefolio;

import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Main extends Activity {
  LinearLayout page;
  Book book;
  byte[] pending;
  int ink = 0xff103f37, green = 0xff146553, mint = 0xffdcf3de, white = -1;

  int dp(int x) {
    return Math.round(x * getResources().getDisplayMetrics().density);
  }

  GradientDrawable bg(int color) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(17));
    return g;
  }

  void put(View v) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.bottomMargin = dp(12);
    page.addView(v, p);
  }

  void txt(String s, int size, int color, int back) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setLineSpacing(dp(3), 1);
    if (back != 0) {
      t.setBackground(bg(back));
      int p = dp(17);
      t.setPadding(p, p, p, p);
    }
    if (size >= 22) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
    put(t);
  }

  void note(String s) {
    txt(s, 15, ink, 0);
  }

  void btn(String s, View.OnClickListener f) {
    Button b = new Button(this);
    b.setText(s);
    b.setAllCaps(false);
    b.setTextSize(16);
    b.setTextColor(white);
    b.setBackground(bg(green));
    b.setMinHeight(dp(54));
    b.setOnClickListener(f);
    put(b);
  }

  void screen(String title) {
    ScrollView sc = new ScrollView(this);
    sc.setBackgroundColor(0xfff3f6ef);
    page = new LinearLayout(this);
    page.setOrientation(1);
    page.setPadding(dp(21), dp(30), dp(21), dp(34));
    page.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
    if (Build.VERSION.SDK_INT >= 30)
      page.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
    sc.addView(page);
    setContentView(sc);
    txt("G R O V E     /     PRIVATE     •     OFFLINE", 13, green, 0);
    txt(title, 29, ink, 0);
  }

  public void onCreate(Bundle b) {
    super.onCreate(null);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    home();
  }

  protected void onSaveInstanceState(Bundle b) {
    b.clear();
  }

  protected void onPause() {
    home();
    super.onPause();
  }

  public void onBackPressed() {
    home();
    finishAndRemoveTask();
  }

  void home() {
    book = null;
    screen("Portfolio check");
    txt(
        "13% annualized stretch goal\n\n"
            + "Start fresh each time. Choose today’s balances from your phone or enter totals for"
            + " Groww, HDFC SmartWealth and other accounts.",
        17, white, ink);
    btn("Equity & FD planner", x -> planner());
    btn(
        "Choose one or more CSVs",
        v ->
            startActivityForResult(
                new Intent(Intent.ACTION_GET_CONTENT)
                    .setType("*/*")
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    .putExtra(Intent.EXTRA_LOCAL_ONLY, true),
                1));
    btn(
        "Enter balances",
        v -> {
          book = new Book();
          form();
        });
    txt("Private by default", 22, ink, 0);
    note(
        "Switching away clears your view and entries. No login, network access or automatic saves."
            + " Only an explicit export keeps a report. Existing files stay on your phone.");
    txt("CSV format", 22, ink, 0);
    note(
        "UTF-8 • Name, Invested, Current Value, Monthly SIP, Date\n\n"
            + "SIP and Date are optional. Use YYYY-MM-DD for each deposit and its current value."
            + " Enter the planned SIP once per fund. Omit totals, duplicate holdings and"
            + " withdrawals. Use fresh values as of today.");
  }

  EditText field(String hint, boolean date) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setTextColor(ink);
    e.setHintTextColor(0xff556e64);
    e.setSingleLine();
    e.setSaveEnabled(false);
    e.setImeOptions(0x1000000);
    e.setInputType(date ? 20 : 8194);
    put(e);
    return e;
  }

  void form() {
    screen("Add a balance");
    note(
        "Use one entry per account, or one per deposit for XIRR. Switching apps clears all"
            + " entries.");
    Spinner sp = new Spinner(this);
    sp.setAdapter(
        new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[] {"Groww", "HDFC SmartWealth", "Other"}));
    put(sp);
    EditText c = field("Invested ₹", false),
        v = field("Current value ₹", false),
        s = field("Monthly SIP ₹  (optional)", false),
        d = field("Deposit YYYY-MM-DD  (optional)", true);
    btn(
        "Calculate",
        x -> {
          try {
            book.add(
                sp.getSelectedItem().toString(),
                c.getText().toString(),
                v.getText().toString(),
                s.getText().toString(),
                d.getText().toString());
            report();
          } catch (Exception ex) {
            alert("Check amounts and date. Invested must be positive.");
          }
        });
    btn(
        "Cancel",
        x -> {
          if (book.rows.isEmpty()) home();
          else report();
        });
  }

  void alert(String s) {
    Toast.makeText(this, s, Toast.LENGTH_LONG).show();
  }

  String cash(double x) {
    return String.format(Locale.US, "₹%,.2f", x);
  }

  String pct(double x) {
    return Double.isNaN(x) ? "Unavailable" : String.format(Locale.US, "%.2f%%", x);
  }

  String summary() {
    double r = book.xirr(), diff = book.value - book.fv(.13);
    return "Invested    "
        + cash(book.cost)
        + "\nGain    "
        + cash(book.value - book.cost)
        + "  ("
        + pct(100 * (book.value / book.cost - 1))
        + ")\nMonthly SIP    "
        + cash(book.sip)
        + "\nAnnualized XIRR    "
        + pct(r)
        + "\n\n"
        + (book.dated
            ? "13% path today    "
                + cash(book.fv(.13))
                + "\n"
                + cash(Math.abs(diff))
                + (diff < 0 ? " below goal" : " above goal")
            : "Add a date for every deposit to compare with the 13% path.");
  }

  String plan(int y) {
    double a = book.project(.13, y), b = book.project(.08, y);
    return "At 13%     "
        + cash(a)
        + "\nAt 8%       "
        + cash(b)
        + "\n\nAt 8%, matching the higher projection would take an extra "
        + cash((a - b) / book.factor(.08, y))
        + " per month. Check your budget before increasing a SIP.";
  }

  String row(Book.Lot r) {
    return r.name
        + "  •  "
        + (r.date.isEmpty() ? "Undated" : r.date)
        + "\n"
        + cash(r.cost)
        + " → "
        + cash(r.value)
        + "\nMonthly SIP   "
        + cash(r.sip);
  }

  void report() {
    screen("Today’s overview");
    note(book.today + "   /   " + book.rows.size() + " entries   /   INR");
    txt(cash(book.value), 26, white, ink);
    txt(summary(), 16, ink, white);
    btn("Plan future investments", x -> planner());
    btn("Add another balance", x -> form());
    btn("Clear session", x -> home());
    txt("Future value", 23, ink, 0);
    Spinner years = new Spinner(this);
    years.setAdapter(
        new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[] {"1 year", "5 years", "10 years", "15 years", "20 years"}));
    years.setSelection(2);
    put(years);
    txt(plan(10), 16, ink, mint);
    TextView t = (TextView) page.getChildAt(page.getChildCount() - 1);
    years.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          public void onNothingSelected(AdapterView<?> p) {}

          public void onItemSelected(AdapterView<?> p, View v, int i, long id) {
            if (book != null) t.setText(plan(new int[] {1, 5, 10, 15, 20}[i]));
          }
        });
    note(
        "Illustrations only. Month-end SIPs, constant annual rates, before taxes and costs. XIRR"
            + " uses actual days ÷ 365. Short holding periods can distort annualized returns. No"
            + " live prices.");
    txt("Review entries", 22, ink, 0);
    note(
        "Check for overlapping holdings across providers. Verify totals against your apps before"
            + " acting.");
    btn("Export Markdown & clear", x -> export());
    note(
        "Plain text. Choose a private folder. Opening the save picker ends this session even if"
            + " cancelled.");
    StringBuilder list = new StringBuilder();
    for (Book.Lot r : book.rows) list.append(row(r)).append("\n\n");
    txt(list.toString(), 15, ink, white);
  }

  void planner() {
    screen("Equity first");
    txt(
        "13% annualized  /  stretch goal\n\n"
            + "Direct new long-term savings toward equity. Review surplus deposits at maturity."
            + " Keep emergency, relocation and near-term money separate.",
        16, white, ink);
    note(
        "Model a monthly budget for 10+ years. This includes existing SIPs. Enter zero to model"
            + " only an FD transfer.");
    EditText monthly = field("Total monthly budget ₹", false);
    if (book != null && book.sip > 0) monthly.setText(String.format(Locale.US, "%.2f", book.sip));
    note(
        "Optional • Enter an FD amount available at maturity and how much of it to protect. Leave"
            + " both blank to skip.");
    EditText fd = field("Maturing FD ₹", false), reserve = field("Keep aside ₹", false);
    Spinner months = new Spinner(this);
    months.setAdapter(
        new ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[] {"Spread over 24 months", "Spread over 18 months"}));
    put(months);
    btn(
        "Preview allocation",
        v -> {
          try {
            double m = Book.amount(monthly.getText().toString());
            double f = fd.length() == 0 ? 0 : Book.amount(fd.getText().toString());
            if (f > 0 && reserve.length() == 0) {
              alert("Enter the reserve, including zero if already covered.");
              return;
            }
            double keep = reserve.length() == 0 ? 0 : Book.amount(reserve.getText().toString());
            int n = months.getSelectedItemPosition() == 0 ? 24 : 18;
            allocation(m, f, keep, n);
          } catch (IllegalArgumentException e) {
            alert(
                "Check amounts. Reserve must fit within the FD and the investment must be"
                    + " positive.");
          }
        });
    btn(
        book == null ? "Back to home" : "Back to overview",
        v -> {
          if (book == null) home();
          else report();
        });
  }

  void allocation(double m, double f, double keep, int n) {
    double transfer = Book.transfer(m, f, keep, n), total = m + transfer;
    screen("Monthly allocation");
    txt(cash(total), 26, white, ink);
    String intro =
        "Monthly savings   "
            + cash(m)
            + "\nFrom FD   "
            + cash(transfer)
            + " / month for "
            + n
            + " months\nReserve   "
            + cash(keep)
            + "\nAfter month "
            + n
            + "   "
            + cash(m)
            + " / month";
    note(intro);
    note(
        "Illustrative aggressive split • 95% equity, 5% gold, 0% new FD. Amounts are monthly"
            + " totals. Subtract any continuing SIPs before adding more.");
    String[] names = {
      "Nifty 50 index",
      "Parag Parikh Flexi Cap",
      "Nifty Next 50 index",
      "SBI Contra",
      "Diversified mid-cap",
      "Bandhan Small Cap",
      "Gold ETF"
    };
    StringBuilder split = new StringBuilder();
    for (int i = 0; i < names.length; i++) {
      int w = Book.weights[i];
      split
          .append(names[i])
          .append("   ")
          .append(w)
          .append("%\n")
          .append(cash(total * w / 100))
          .append("   →   ")
          .append(cash(m * w / 100))
          .append("\n\n");
    }
    note("During transfer   →   After transfer");
    txt(split.toString().trim(), 16, ink, white);
    String risk =
        "If the equity portion of one month’s investments fell 35% and gold stayed flat, that"
            + " month’s loss would be "
            + cash(total * .95 * .35)
            + ". Losses could be larger. Reconsider this split if that risk is uncomfortable.";
    txt(risk, 16, ink, mint);
    note(
        "This split applies to contributions only. An FD transfer moves existing wealth. It is not"
            + " additional income. Check fund overlap, tax and exit loads before changing existing"
            + " positions. No returns are guaranteed.");
    btn("Change inputs", v -> planner());
    btn(
        "Export plan & clear",
        v ->
            saveText(
                "# Equity first • 13% annualized stretch goal\n\n"
                    + intro
                    + "\n\n## Monthly amounts during and after transfer\n\n"
                    + split
                    + risk
                    + "\n\nIllustration only. No guaranteed return."));
    note(
        "Plain text. Exporting clears the session, including any imported balances. The plan export"
            + " excludes holdings.");
    btn(
        book == null ? "Clear & return home" : "Back to overview",
        v -> {
          if (book == null) home();
          else report();
        });
  }

  void export() {
    StringBuilder md =
        new StringBuilder(
            "# Grove • "
                + book.today
                + "\n\nValue "
                + cash(book.value)
                + "\n\n"
                + summary()
                + "\n\n## 10-year illustration\n\n"
                + plan(10)
                + "\n\n## Entries\n");
    for (Book.Lot r : book.rows)
      md.append("\n    ").append(row(r).replace("\n", "\n    ")).append("\n");
    saveText(md.toString());
  }

  void saveText(String body) {
    pending = body.getBytes(StandardCharsets.UTF_8);
    startActivityForResult(
        new Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("text/markdown")
            .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            .putExtra(Intent.EXTRA_TITLE, "Grove-" + java.time.LocalDate.now() + ".md"),
        2);
  }

  void load(Uri u) throws Exception {
    if (!"content".equals(u.getScheme())) throw new IOException();
    try (InputStream in = getContentResolver().openInputStream(u);
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      byte[] b = new byte[8192];
      int n;
      while ((n = in.read(b)) != -1) {
        if (out.size() + n > 1000000) throw new IOException();
        out.write(b, 0, n);
      }
      book.load(out.toString("UTF-8"));
    }
  }

  protected void onActivityResult(int req, int code, Intent data) {
    super.onActivityResult(req, code, data);
    try {
      if (code != RESULT_OK || data == null) return;
      if (req == 2) {
        if (pending == null) {
          alert("Session expired. Please export again.");
          return;
        }
        try (OutputStream out = getContentResolver().openOutputStream(data.getData(), "wt")) {
          out.write(pending);
        }
        alert("Report saved");
      } else if (req == 1) {
        book = new Book();
        ClipData group = data.getClipData();
        if (group == null) load(data.getData());
        else {
          if (group.getItemCount() > 8) throw new IOException();
          for (int i = 0; i < group.getItemCount(); i++) load(group.getItemAt(i).getUri());
        }
        report();
      }
    } catch (Exception e) {
      home();
      alert(
          req == 1
              ? "Import failed. Check CSV columns, dates and amounts. Up to 8 files, 1 MB each,"
                    + " 1,500 rows total."
              : "Could not save report.");
    } finally {
      if (pending != null) Arrays.fill(pending, (byte) 0);
      pending = null;
    }
  }
}
