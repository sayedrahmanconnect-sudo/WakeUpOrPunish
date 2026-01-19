# How to Upload Your Project to GitHub

Since you have the project files ready locally, follow these steps to upload them to a new GitHub repository.

## Prerequisites
*   You must have **Git** installed on your computer.
*   You must have a **GitHub account**.

## Step 1: Create a Repository on GitHub
1.  Log in to [GitHub.com](https://github.com).
2.  Click the **+** icon in the top-right corner and select **New repository**.
3.  **Repository name**: Enter `WakeUpOrPunish` (or your preferred name).
4.  **Description**: (Optional) "An unescapable Android alarm app."
5.  **Public/Private**: Choose who can see your code.
6.  **Initialize this repository with**: DO NOT check any of these boxes (README, .gitignore, License) because we already created them locally.
7.  Click **Create repository**.
8.  Copy the HTTPS URL provided (it looks like `https://github.com/YourUsername/WakeUpOrPunish.git`).

## Step 2: Push Your Local Code (Using Terminal/Command Prompt)
Open your terminal (Command Prompt, PowerShell, or Git Bash) and navigate to this project folder. Then run these commands one by one:

1.  **Initialize Git**:
    ```bash
    git init
    ```

2.  **Add all files**:
    (The `.gitignore` file we created will automatically stop junk files from being added)
    ```bash
    git add .
    ```

3.  **Commit the files**:
    ```bash
    git commit -m "Initial commit: App structure, README, and ignore rules"
    ```

4.  **Rename branch to main**:
    ```bash
    git branch -M main
    ```

5.  **Link to your GitHub repo**:
    (Replace `<YOUR_REPO_URL>` with the link you copied in Step 1)
    ```bash
    git remote add origin <YOUR_REPO_URL>
    ```
    *Example: `git remote add origin https://github.com/SayedBinRahman/WakeUpOrPunish.git`*

6.  **Upload (Push) the code**:
    ```bash
    git push -u origin main
    ```

## Alternative: Using GitHub Desktop
If you prefer a visual interface:
1.  Download and install **GitHub Desktop**.
2.  Open it and go to **File** > **Add Local Repository**.
3.  Browse to this folder (`.../WakeUpOrPunish`) and click **Add Repository**.
4.  It will ask to create a repository since one doesn't exist. Click **Create Repository**.
5.  Click **Publish repository** in the top toolbar to send it to GitHub.
