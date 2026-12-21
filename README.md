# Groove Finance 9.0

An offline Android planner for people who want to understand spending and investments without linking brokerage or bank credentials. Built in Java for Android 8 and later.

## Try it in two minutes

1. Set up a device lock, unlock the demo and tap **Explore a sample**. No inbox permission or bank files are needed.
2. Compare six months of fictional expenses and inspect the sample portfolio. The three example positions cost ₹188,000 and have a combined value of ₹199,800.
3. Exit the sample. Under **Actions → Plan**, add a fictional monthly contribution using the mandate editor. Mark one instalment skipped and switch to the next month. The regular amount stays intact.
4. For a file-based test, import [the synthetic portfolio](examples/demo.csv) or compare [two synthetic fund disclosures](examples/overlap.csv) under **Fund overlap**. The common weight is 35%.

## Discover & Invest

Open **Home → Discover & Invest → Find a fund**. The public build generates three fictional schemes locally using `research.py`. Search for **index**, open a result, select **Choose a fund to compare**, then select the other index and compare. The chart rebases both series to 100 over the same recent period. The risk table labels the window for each fund.

**Where should this go?** starts from skipped contributions. With the protection preference, the whole amount stays accessible. Try a hypothetical ₹4,000 surplus, ₹58,000 in separate reserves, ₹10,000 in monthly essentials and 12 years. With the loss scenario enabled, the example reserves ₹2,000 to reach six months of essentials and models ₹2,000 in broad equity. The six-month buffer and ten-year horizon are planning assumptions. No instructions are sent to a broker.

The offline analysis calculates the distribution of annualised returns over overlapping 3-, 5- and 10-year periods using month ends. It excludes the current partial month. Risk statistics cover up to 60 complete months. Drawdown uses available observations, monthly in the synthetic example. Downside deviation uses the root mean square of monthly negative returns with gains set to zero, annualised by √12. Return divided by volatility is a descriptive ratio. It is not a forecast or a Sharpe ratio.

The demo contains no downloaded market files or personal holdings. Its generated data cannot validate investment performance. Actual availability, fees, manager tenure and benchmark tracking require current issuer disclosures.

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

This compiles the calculation classes and runs eleven Java test programs with assertions enabled. Coverage includes refunds, duplicate alerts, competing debits, month rollover, spending outliers, rolling windows, investment arithmetic, encrypted backup recovery, invalid backup rejection and reduced export checks.

For an unsigned APK, install Android SDK Platform 35 and Build Tools 35.0.1. Set ANDROID_HOME or supply ANDROID_JAR and BUILD_TOOLS directly.

~~~sh
python build.py --apk
~~~

The output is build/grove-unsigned.apk. Sign with your own local Android development key before installing. The demo has its own application ID, app.groove.portfolio.demo.

## Security workflow

- **Unlock** uses Android's system prompt for a strong biometric or the phone credential on Android 11 and later. Older supported versions use device credentials. The app never receives a fingerprint or screen PIN.
- **Hide** locks the entire dashboard. Switching away blanks the view. Unsaved work can be lost. Returning from the Android file picker requires another unlock.
- **Local storage** uses an Android Keystore AES key and authenticated AES-GCM encryption. The UI gates access after authentication. The key itself does not require a separate biometric operation per use. Migration checks the encrypted data against the original before clearing old app records.
- **More → Security & backup** creates a portable encrypted file with a separate passphrase. The format uses a random 16-byte salt, PBKDF2-HMAC-SHA256 with 600,000 iterations and AES-256-GCM with a fresh 12-byte IV. Use at least 16 characters. Verify a backup by opening it and selecting **Keep current data**. Restoring requires explicit confirmation and replaces saved records.
- **Reduced AI summary** emits only rounded income, net spending and investment totals for up to 12 completed months. Each month has a relative label. There are no transaction descriptions, account identifiers, questions or holding names. This reduces disclosure but distinctive patterns can remain identifiable.

## Privacy and limits

The manifest requests no Internet permission and disables Android backup. SMS reading is optional and grants broad inbox access when enabled. Android or installer restrictions may prevent SMS access. Notification permission is optional. Selected files are processed on the device. The reminder toggle is stored separately. Backup files exclude unsaved imports, raw SMS and system permissions. Protect your own exports and keep the recovery passphrase separate. Exported reports may be sensitive and remain wherever the user saves them.

Use fictional data for demonstrations. This repository excludes the personal build, account history, signing material and device provisioning tools. SMS coverage and file formats vary. Matches are estimates, missing securities can understate overlap, and review labels are illustrative rules. Always confirm debits and transfers with the provider. No return is guaranteed.

## Project ownership

Kartik defined the user problem, privacy constraints, monthly decision workflow and acceptance criteria, and tested iterations on Android. OpenAI Codex assisted with implementation, tests, debugging and documentation.
