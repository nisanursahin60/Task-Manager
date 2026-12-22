# Task Manager

A desktop application for assigning and tracking tasks within a company, written in Java with JavaFX. Managers create tasks and follow their progress, and employees work through the steps, track deadlines and ask questions. The interface is in Turkish.

![Java](https://img.shields.io/badge/Java-21-E76F00?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/GUI-JavaFX%2021-1B6AC6)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)

<!-- Add screenshots to docs/ and remove these comment markers:
| Manager | Employee | Calendar |
|---|---|---|
| ![Manager](docs/manager.png) | ![Employee](docs/employee.png) | ![Calendar](docs/calendar.png) |
-->

## Features

**Managers**

- Browse employees by department and search by name, username, department or job title
- Create tasks with steps, dependent sub-steps, a deadline and file attachments
- Assign a task to one or more employees; department managers see only their own department when assigning
- Edit assigned tasks and see who has completed them
- Read questions sent by employees

**Employees**

- View tasks by category: all, new, due soon, starred, completed and overdue
- Tick off steps with a progress bar; a dependent sub-step unlocks when the step before it is done
- See deadlines in a monthly calendar with completion statistics
- Open attached files and send the manager a question about a task

## Data structures

The project was built around choosing a suitable data structure for each job:

| Structure | Where it is used |
|---|---|
| AVL tree | Keeps employees in Turkish alphabetical order for the search page |
| Priority queue | Orders tasks by deadline |
| Hash map | Groups employees by department when assigning a task |
| Hash set | Tracks starred tasks in the employee view |
| Stack | Tracks user sessions and visited views |
| Linked list | Stores users and search results |

The AVL tree is implemented from scratch in [`EmployeeAVLTree.java`](src/main/java/com/example/taskmanager/service/EmployeeAVLTree.java). The others come from the Java Collections Framework.

## Project structure

```text
src/main/
├── java/com/example/taskmanager/
│   ├── Launcher.java     # Entry point
│   ├── Main.java         # JavaFX application
│   ├── controller/       # One controller per page
│   ├── model/            # User and TaskNode
│   └── service/          # Task and user logic, AVL tree
└── resources/com/example/taskmanager/
    ├── *.fxml            # Page layouts
    ├── style.css
    ├── images/
    └── *.json            # Users, tasks and messages
```

## Getting started

Requires JDK 21 or later. Maven does not need to be installed, because the repository includes the Maven Wrapper.

```bash
git clone https://github.com/nisanursahin60/Task-Manager.git
cd Task-Manager
sh mvnw javafx:run      # Windows: .\mvnw.cmd javafx:run
```

Run the command from the project root, because tasks and messages are saved to files under `src/main/resources`. To sign in, use one of the accounts in `src/main/resources/com/example/taskmanager/users.json`.

## Known limitations

This is a learning project and is not ready for production use.

- Passwords are stored as plain text in a JSON file.
- Data is kept in local files, so the application does not sync between computers.
- Attachments are saved as file paths and open only on a computer that has the file at the same path.
- There are no automated tests yet.

## Contributors

Developed as a team project by [nisanursahin60](https://github.com/nisanursahin60), [fatmatanriverdi23](https://github.com/fatmatanriverdi23), nazaltinbas and ilknur.
