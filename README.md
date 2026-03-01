# WatchSpend

WatchSpend is an Android app that helps you automatically track your daily spending by parsing your SMS messages. It extracts transaction amounts directly from your bank or payment notifications and presents a summarized view of your expenses.

## Features

- **Automatic Expense Tracking**: Reads SMS messages to identify spending using customizable regex filters.
- **Spending Summary**: Views expenses grouped by day and sender.
- **Time Filter**: Filter expenses by Today, 1 Week, 10 Days, or 1 Month.
- **Filtering by Sender**: Select specific senders to include or exclude from your spending calculation.
- **Today Spend Widget**: A home screen widget that shows your total spending for today at a glance.
- **Customizable Regex Settings**: Configure the regex used to match transaction messages and extract amounts.

## Permissions

- `READ_SMS`: Required to read your notifications and extract transaction details.

## Environment

This project is built for Android (Target API 31).

## Getting Started

1. Clone this repository.
2. Open the project in Android Studio.
3. Build and run the project on an Android device or emulator.
4. Grant the SMS reading permission to the application upon launching.
