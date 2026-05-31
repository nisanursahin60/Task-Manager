package com.example.taskmanager.controller;

import com.example.taskmanager.model.TaskNode;
import com.example.taskmanager.model.User;
import com.example.taskmanager.service.TaskService;
import com.example.taskmanager.service.UserService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTreeCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import java.awt.Desktop;
import java.io.File;
import java.util.*;

public class AddTaskController {

    @FXML private TextField titleField;
    @FXML private TextField stepInputField;
    @FXML private ListView<String> stepsListView;
    @FXML private DatePicker deadlinePicker;
    @FXML private TreeView<String> employeeTreeView;
    @FXML private TextField personelArama;
    @FXML private TextArea descriptionField;
    @FXML private VBox secilenDosyalarKutusu;
    @FXML private Button kaydetButonu;
    private final List<String> secilenDosyaYollari = new ArrayList<>();
    private final ObservableList<String> stepsList = FXCollections.observableArrayList();
    private final UserService userService = UserService.getInstance();
    private boolean isEditing = false;
    private String editingTaskId = null;

    @FXML
    public void initialize() {
        stepsListView.setItems(stepsList);
        setupEmployeeTree();

        personelArama.textProperty().addListener((observable, oldValue, newValue) -> {
            filterEmployeeTree(newValue);
        });

        //seçilen adıma alt adım eklemek için
        stepsListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                stepInputField.setPromptText("Seçilen adıma alt adım ekle...");
            } else {
                stepInputField.setPromptText("Yeni bir ana adım yaz...");
            }
        });

        //boşluğa tıklanınca seçimi kaldır
        stepsListView.setOnMouseClicked(e -> {
            if (e.getTarget() instanceof ListView) {
                stepsListView.getSelectionModel().clearSelection();
            }
        });

        stepsListView.setCellFactory(param -> new ListCell<String>() {
            private final HBox container = new HBox();
            private final Label stepText = new Label();
            private final Label deleteBtn = new Label("-");
            private final Region spacer = new Region();

            {
                container.setAlignment(Pos.CENTER_LEFT);
                HBox.setHgrow(spacer, Priority.ALWAYS);
                deleteBtn.getStyleClass().add("delete-step-btn");
                stepText.getStyleClass().add("step-item-text");

                container.getChildren().addAll(stepText, spacer, deleteBtn);

                deleteBtn.setOnMouseClicked(event -> {
                    String item = getItem();
                    if (item != null) {
                        stepsList.remove(item);
                        stepsListView.getSelectionModel().clearSelection(); //silindikten sonra seçimi bırak
                        reorderSteps();
                    }
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    //alt adımlar için girintili gösterim
                    if (item.startsWith("[DEPENDENT]")) {
                        String clean = item.replace("[DEPENDENT]", "").trim();
                        stepText.setText(clean);
                        container.setStyle("-fx-padding: 0 0 0 25;");
                    } else {
                        stepText.setText(item);
                        container.setStyle("-fx-padding: 0;"); //ana adımsa girinti yok
                    }
                    setGraphic(container);
                }
            }
        });
    }

    //departmana göre çalışanları ayırıp listeler
    private void setupEmployeeTree() {
        CheckBoxTreeItem<String> rootItem = new CheckBoxTreeItem<>("Şirket Kadrosu");
        rootItem.setExpanded(true);

        //genel müdür değilse sadece kendi departmanındaki çalışanları listeler
        User currentUser = userService.getCurrentUser().orElse(null);
        boolean isSuperAdmin = currentUser != null && currentUser.getDepartment().equals("Yönetim");

        /** HASH MAP - çalışanları departmanlara göre gruplayıp ağaç görünümüne aktarmak için */
        Map<String, List<User>> departmentMap = new HashMap<>();

        //departman anahtarları eşsiz olarak açılır ve çalışan listeleri değer olarak atanır
        for (User user : userService.getAllEmployees()) {

            if (!isSuperAdmin && !user.getDepartment().equals(currentUser.getDepartment())) {
                continue;
            }
            departmentMap.computeIfAbsent(user.getDepartment(), k -> new ArrayList<>()).add(user);
        }

        for (Map.Entry<String, List<User>> entry : departmentMap.entrySet()) {
            CheckBoxTreeItem<String> deptItem = new CheckBoxTreeItem<>(entry.getKey());

            for (User employee : entry.getValue()) {
                CheckBoxTreeItem<String> empItem = new CheckBoxTreeItem<>(
                        employee.getFullName() + " (@" + employee.getUsername() + ")"
                );
                deptItem.getChildren().add(empItem);
            }
            rootItem.getChildren().add(deptItem);
        }

        employeeTreeView.setRoot(rootItem);
        employeeTreeView.setCellFactory(CheckBoxTreeCell.forTreeView());
    }
    private void filterEmployeeTree(String filter) {
        if (filter == null || filter.isEmpty()) {
            setupEmployeeTree();
            return;
        }

        CheckBoxTreeItem<String> filteredRoot = new CheckBoxTreeItem<>("Arama Sonuçları");
        filteredRoot.setExpanded(true);

        for (User user : userService.getAllEmployees()) {
            if (user.getFullName().toLowerCase().contains(filter.toLowerCase())) {
                CheckBoxTreeItem<String> item = new CheckBoxTreeItem<>(user.getFullName() + " (@" + user.getUsername() + ")");
                filteredRoot.getChildren().add(item);
            }
        }
        employeeTreeView.setRoot(filteredRoot);
    }

    @FXML
    private void handleAddStep() {
        String stepText = stepInputField.getText().trim();
        if (!stepText.isEmpty()) {
            int selectedIdx = stepsListView.getSelectionModel().getSelectedIndex();

            //eğer bir adım seçiliyse, onun altına "Alt Adım" olarak ekle
            if (selectedIdx >= 0) {
                stepsList.add(selectedIdx + 1, "[DEPENDENT] " + stepText);
                stepsListView.getSelectionModel().clearSelection(); //ekledikten sonra seçimi bırak
            } else {
                //seçili değilse normal ana adım olarak sona ekle
                stepsList.add(stepText);
            }

            reorderSteps();
            stepInputField.clear();
        }
    }

    //başında [DEPENDENT] olup olmamasına göre adımları sıralar
    private void reorderSteps() {
        List<String> currentTexts = new ArrayList<>();
        List<Boolean> isDependentList = new ArrayList<>();

        for (String s : stepsList) {
            boolean isDep = s.startsWith("[DEPENDENT]");
            String cleanText = s.replace("[DEPENDENT]", "")
                    .replace("•", "")
                    .replaceAll("^\\d+\\.\\s*", "")
                    .trim();

            currentTexts.add(cleanText);
            isDependentList.add(isDep);
        }

        stepsList.clear();

        int mainStepCounter = 1;
        for (int i = 0; i < currentTexts.size(); i++) {
            if (isDependentList.get(i)) {

                stepsList.add("[DEPENDENT] • " + currentTexts.get(i));
            } else {

                stepsList.add(mainStepCounter + ". " + currentTexts.get(i));
                mainStepCounter++;
            }
        }
    }

    //kullanıcının kendi bilgisayarından dosya seçmesini sağlar
    @FXML
    private void dosyaSec() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Göreve Dosya Ekle");

        List<File> files = fileChooser.showOpenMultipleDialog(null);

        if (files != null && !files.isEmpty()) {

            if (secilenDosyaYollari.isEmpty()) {
                secilenDosyalarKutusu.getChildren().clear();
            }

            for (File file : files) {
                if (!secilenDosyaYollari.contains(file.getAbsolutePath())) {
                    secilenDosyaYollari.add(file.getAbsolutePath());

                    HBox dosyaSatiri = new HBox(8);
                    dosyaSatiri.setAlignment(Pos.CENTER_LEFT);

                    Label fileLabel = new Label("📎 " + file.getName());
                    fileLabel.setStyle("-fx-text-fill: white; -fx-font-style: italic; -fx-font-size: 11px; -fx-cursor: hand;");
                    fileLabel.setOnMouseClicked(e -> dosyayiAc(file));

                    Label silBtn = new Label("      ✕");
                    silBtn.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold; -fx-cursor: hand;");

                    silBtn.setOnMouseClicked(e -> {
                        secilenDosyaYollari.remove(file.getAbsolutePath());
                        secilenDosyalarKutusu.getChildren().remove(dosyaSatiri);

                        if (secilenDosyaYollari.isEmpty()) {
                            Label emptyLabel = new Label("Henüz dosya seçilmedi");
                            emptyLabel.setStyle("-fx-text-fill: white; -fx-font-style: italic; -fx-font-size: 11px; -fx-opacity: 0.6;");
                            secilenDosyalarKutusu.getChildren().add(emptyLabel);
                        }
                    });

                    dosyaSatiri.getChildren().addAll(fileLabel, silBtn);
                    secilenDosyalarKutusu.getChildren().add(dosyaSatiri);
                }
            }
        }
    }

    private void dosyayiAc(File file) {
        try {
            if (file.exists()) {
                Desktop.getDesktop().open(file);
            } else {
                showAlert("Hata", "Dosya bulunamadı! Yol: " + file.getAbsolutePath());
            }
        } catch (Exception e) {
            System.err.println("Dosya açılamadı: " + e.getMessage());
        }
    }

    //boş alan kontrolü yaptıktan sonra bir task oluşturarak pencereyi kapatır
    @FXML
    private void handleSave() {
        if (titleField.getText().isEmpty() || deadlinePicker.getValue() == null) {
            showAlert("Hata", "Lütfen görev başlığını ve teslim tarihini giriniz!");
            return;
        }

        List<String> selectedUsernames = new ArrayList<>();
        findSelectedUsernames(employeeTreeView.getRoot(), selectedUsernames);

        if (selectedUsernames.isEmpty()) {
            showAlert("Uyarı", "Lütfen görevin atanacağı çalışanları seçin.");
            return;
        }

        if (isEditing) {
            TaskService.updateTask(
                    editingTaskId,
                    descriptionField.getText(),
                    new ArrayList<>(stepsList),
                    deadlinePicker.getValue(),
                    new ArrayList<>(secilenDosyaYollari),
                    new ArrayList<>(selectedUsernames)
            );

            TaskService.markTasksAsUnseenForEmployees(editingTaskId);
            showAlert("Başarılı", "Görev güncellendi ve çalışanlara bildirim gönderildi.");
            pencereyiKapat();
        } else {
            TaskNode newNode = new TaskNode(
                    titleField.getText(),
                    new ArrayList<>(stepsList),
                    selectedUsernames,
                    deadlinePicker.getValue(),
                    userService.getCurrentUser().map(User::getFullName).orElse("Yönetici"),
                    descriptionField.getText().trim(),
                    new ArrayList<>(secilenDosyaYollari)
            );

            TaskService.addTask(newNode);
            showAlert("Başarılı", "Görev başarıyla eklendi.");
            pencereyiKapat();
        }
    }

    private void pencereyiKapat() {
        javafx.stage.Stage stage = (javafx.stage.Stage) kaydetButonu.getScene().getWindow();
        stage.close();
    }

    private void clearForm() {
        titleField.clear();
        descriptionField.clear();
        stepsList.clear();
        stepInputField.clear();
        deadlinePicker.setValue(null);
        secilenDosyaYollari.clear();
        secilenDosyalarKutusu.getChildren().clear();
        Label emptyLabel = new Label("Henüz dosya seçilmedi");
        emptyLabel.setStyle("-fx-text-fill: white; -fx-font-style: italic; -fx-font-size: 11px; -fx-opacity: 0.6;");
        secilenDosyalarKutusu.getChildren().add(emptyLabel);
    }

    private void findSelectedUsernames(TreeItem<String> item, List<String> list) {
        if (item instanceof CheckBoxTreeItem) {
            CheckBoxTreeItem<String> cbItem = (CheckBoxTreeItem<String>) item;
            if (cbItem.isSelected() && cbItem.isLeaf()) {
                String value = cbItem.getValue();
                if (value.contains("(@")) {
                    String username = value.substring(value.indexOf("@") + 1, value.indexOf(")"));
                    list.add(username);
                }
            }
        }
        for (TreeItem<String> child : item.getChildren()) {
            findSelectedUsernames(child, list);
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    //kullanıcının profiline tıklayarak görev ataması yaparken o kullanıcı seçili gelir
    public void initSelectedUser(String username) {
        if (username == null || username.isEmpty() || employeeTreeView.getRoot() == null) {
            return;
        }
        selectUserInTree(employeeTreeView.getRoot(), username);
    }

    private void selectUserInTree(TreeItem<String> item, String username) {
        if (item instanceof CheckBoxTreeItem) {
            CheckBoxTreeItem<String> cbItem = (CheckBoxTreeItem<String>) item;
            String value = cbItem.getValue();

            if (value != null && value.contains("(@" + username + ")")) {
                cbItem.setSelected(true);

                TreeItem<String> parent = cbItem.getParent();
                while (parent != null) {
                    parent.setExpanded(true);
                    parent = parent.getParent();
                }
                return;
            }
        }

        for (TreeItem<String> child : item.getChildren()) {
            selectUserInTree(child, username);
        }
    }

    //editlemek için görev ekle ekranı, girilmiş bilgilerle birlikte gelir
    public void loadTaskForEdit(TaskNode task) {
        this.isEditing = true;
        this.editingTaskId = task.getId();
        if (kaydetButonu != null) {
            kaydetButonu.setText("GÜNCELLE");
        }

        titleField.setText(task.getTitle());
        titleField.setDisable(true);
        titleField.setStyle("-fx-opacity: 1; -fx-background-color: #e2e8f0; -fx-text-fill: #475569; -fx-background-radius: 4;");

        descriptionField.setText(task.getDescription());
        deadlinePicker.setValue(task.getDeadline());

        stepsList.setAll(task.getSteps());
        secilenDosyaYollari.clear();
        secilenDosyalarKutusu.getChildren().clear();

        if (task.getAttachedFiles() != null) {
            for (String path : task.getAttachedFiles()) {
                File file = new File(path);
                secilenDosyaYollari.add(path);
                dosyaKutusunaEkle(file);
            }
        }
        if (task.getAssignedEmployees() != null) {
            for (String username : task.getAssignedEmployees()) {
                initSelectedUser(username);
            }
        }
    }

    private void dosyaKutusunaEkle(File file) {
        HBox row = new HBox(8);
        Label lbl = new Label("📎 " + file.getName());
        lbl.setStyle("-fx-text-fill: white; -fx-font-style: italic; -fx-cursor: hand;");
        Label del = new Label("      ✕");
        del.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold; -fx-cursor: hand;");
        del.setOnMouseClicked(e -> {
            secilenDosyaYollari.remove(file.getAbsolutePath());
            secilenDosyalarKutusu.getChildren().remove(row);
        });
        row.getChildren().addAll(lbl, del);
        secilenDosyalarKutusu.getChildren().add(row);
    }
}