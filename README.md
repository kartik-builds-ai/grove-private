# Grove Private

**An offline Android portfolio planner for Indian investors.** Compare investment returns, model monthly contributions and plan a gradual move from fixed deposits into equity without connecting a brokerage account.

Java · Android 8.0+ · Python build script · No requested Android permissions

## Product decision

The central trade-off was convenience versus privacy. Live account syncing would require provider integrations and session management. Grove instead accepts manually entered balances or CSV files selected through Android. Switching away clears the working view, so users should gather their files before starting. A Markdown report is saved only through an explicit export.

## Two-minute demo

1. Open **Choose one or more CSVs** and select [demo.csv](examples/demo.csv). All example data is synthetic.
2. Check the totals. The sample has INR 50,000 invested, INR 56,100 in current value and INR 4,000 in planned monthly contributions. The simple gain is 12.2%. Annualized return depends on the valuation date.
3. Open **Plan future investments**. Enter a monthly budget of INR 4,000, a maturing deposit of INR 120,000 and a reserve of INR 48,000.
4. Choose 24 months. The monthly allocation rises to INR 7,000 for two years, then returns to INR 4,000. The transfer reallocates existing wealth, so counting it as new savings would overstate portfolio growth.

## How the model works

| Question | Implementation |
| --- | --- |
| How did irregular deposits perform? | Solve for the annual rate that grows dated contributions to today's value using bisection and actual days divided by 365. Missing dates or an unbracketed solution return unavailable. |
| What could recurring contributions grow to? | Convert an effective annual rate to a monthly rate and add month-end contributions. Compare 8% and 13% scenarios over 1, 5, 10, 15 or 20 years. |
| What can be transferred from a deposit? | Subtract the protected reserve and divide the remainder across 18 or 24 months. Reject a reserve larger than the deposit. |
| What if equities fall? | Apply a hypothetical 35% decline to the equity portion of one month's allocation, with gold held flat. |

[Book.java](src/Book.java) contains the financial model and CSV parser. [Main.java](src/Main.java) handles native Android views, lifecycle events and document selection. The model can be tested without an emulator.

## Build and test

Use Python 3.9+ and JDK 17 with java, javac and jar on PATH. From the project root run

~~~sh
python build.py
~~~

For Android packaging, install SDK Platform 35 and Build Tools 35.0.1 and set ANDROID_HOME to the SDK directory. Alternatively set ANDROID_JAR and BUILD_TOOLS directly.

~~~sh
python build.py --apk
~~~

This runs the [model tests](tests/Test.java), compiles the app and produces build/grove-unsigned.apk. Sign with your own Android signing key before installation. Never commit keys or credentials. The build uses Android SDK tools directly and requires no third-party runtime libraries.

## Scope and limitations

- Use UTF-8 CSVs with Name, Invested and Current Value. Monthly SIP and Date are optional. Use YYYY-MM-DD and one row per deposit for XIRR. Enter each planned SIP only once.
- The model assumes positive deposits and current valuations. Withdrawals, taxes, fees and live price feeds are outside its scope. The allocation is an illustrative fixed mix, not a suitability assessment or trading system.
- The app requests no network permission and has no portfolio database. Files selected or exported through the system picker remain under the user's control. Exports are plain text.
- Local checks covered the calculation model, Android packaging and manifest permissions. Device-level testing remains open.

## AI-assisted development

Kartik defined the user problem, privacy requirements, investment scenarios and product priorities. OpenAI Codex assisted with implementation, test development, debugging and documentation. The project demonstrates how product requirements translate into financial calculations and testable Android behavior.
