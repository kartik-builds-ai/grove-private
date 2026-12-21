# Groove Finance

An offline Android planner for people who want to understand spending and investments without linking brokerage or bank credentials. Built in Java for Android 8 and later.

## Try it in two minutes

1. Launch the demo and tap **Explore a sample**. No inbox permission or bank files are needed.
2. Compare six months of fictional expenses and inspect the sample portfolio. The three example positions cost ₹188,000 and have a combined value of ₹199,800.
3. Exit the sample. Under **Actions → Plan**, add a fictional monthly contribution using the mandate editor. Mark one instalment skipped and switch to the next month. The regular amount stays intact.
4. For a file-based test, import [the synthetic portfolio](examples/demo.csv) or compare [two synthetic fund disclosures](examples/overlap.csv) under **Fund overlap**. The common weight is 35%.

## How it works

- **Reconciliation** uses statement rows as the spending ledger for that session. SMS helps classify transactions. Competing matches stay ambiguous instead of assigning the first matching amount.
- **Spending review** compares the current period with up to six prior months using a median and median absolute deviation. A tagged one-off stays in actual spending but leaves the routine estimate.
- **Investments** include XIRR, SIP projections and overlap by security identifier. Overlap sums the smaller reported percentage for each shared ISIN on the same date.
- **Monthly checklist** separates a skipped instalment from permanent changes. The app never places orders.

## Build and test

Install Python 3.9+ and JDK 17 with java, javac and jar on PATH. Run from the project root.

~~~sh
python build.py
~~~

This compiles the calculation classes and runs nine Java test programs with assertions enabled. Coverage includes refunds, duplicate alerts, competing debits, month rollover, spending outliers and investment arithmetic.

For an unsigned APK, install Android SDK Platform 35 and Build Tools 35.0.1. Set ANDROID_HOME or supply ANDROID_JAR and BUILD_TOOLS directly.

~~~sh
python build.py --apk
~~~

The output is build/grove-unsigned.apk. Sign with your own local Android development key before installing. The demo has its own application ID, app.groove.portfolio.demo.

## Privacy and limits

The manifest requests no Internet permission and disables Android backup. SMS reading is optional and grants broad inbox access when enabled. Android or installer restrictions may prevent SMS access. Notification permission is optional. Selected files are processed on the device. Saved positions, preferences, corrections and checklist state use app storage. Exported reports may be sensitive and remain wherever the user saves them.

Use fictional data for demonstrations. This repository excludes the personal build, account history, signing material and device provisioning tools. SMS coverage and file formats vary. Matches are estimates, missing securities can understate overlap, and review labels are illustrative rules. Always confirm debits and transfers with the provider. No return is guaranteed.

## Project ownership

Kartik defined the user problem, privacy constraints, monthly decision workflow and acceptance criteria, and tested iterations on Android. OpenAI Codex assisted with implementation, tests, debugging and documentation.
