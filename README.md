# 🎮 Java Tic-Tac-Toe Game

A feature-rich **Java Swing Desktop Application** that allows players to enjoy Tic-Tac-Toe in Offline 2-Player Mode, play against an AI opponent, or compete with friends through Online Multiplayer.

## 🚀 Features

- **Offline 2-Player Mode:** Play with a friend on the same computer.
- **AI Opponent:** Play against computer AI.
- **Three Difficulty Levels:** Easy, Medium, and Hard.
- **Online Multiplayer:** Play with friends using network connectivity.
- **Room-Based Gameplay:** Join online games using an invite code.
- **Score Tracking:** Track player scores.
- **Automatic Result Detection:** Detects wins, losses, and draws.
- **Rematch Option:** Play another round.

## 🛠️ Technologies Used

- Java
- Java Swing
- Java AWT
- Java Socket Programming
- Minimax Algorithm
- Object-Oriented Programming (OOP)

## 💻 Requirements

- Java JDK 17 or above
- VS Code or any Java-supported IDE
- Internet connection for Online Multiplayer

## 📥 Installation

1. Clone this repository:

   ```bash
   git clone https://github.com/Shaikh0073/Tic-Tac-Toe-Game.git
   ```

2. Open the project folder in VS Code.

3. Compile the Java file:

   ```bash
   javac TicTacToe.java
   ```

4. Run the application:

   ```bash
   java TicTacToe
   ```

## 🌐 Online Multiplayer Setup

The application uses Java Socket Programming for online multiplayer communication.

### Start the Game Server

```bash
java TicTacToe server 5000
```

### Connect Players

1. Start the server on a publicly accessible machine.
2. Configure the server's public IP address and port in the application.
3. Allow TCP port 5000 through the server firewall.
4. Open the game on both players' computers.
5. Select Online Multiplayer.
6. Create or join a room using the invite code.

**Note:** For playing across different networks, the server must be deployed on a public server such as AWS Lightsail. The default localhost connection works only on the same computer.

## 📂 Project Structure

```text
Tic-Tac-Toe-Game/
│
├── TicTacToe.java
├── README.md
└── .gitignore
```

## 🎯 Project Objective

The objective of this project is to develop an interactive Tic-Tac-Toe desktop game while implementing Java programming concepts, GUI development, artificial intelligence, and network communication.

## 👨‍💻 Developer

**Shaikh Awez**

GitHub: [@Shaikh0073](https://github.com/Shaikh0073)

Branch: SY AI & ML

## 📄 License

This project is created for educational and learning purposes.

---

⭐ If you like this project, consider giving it a star!
