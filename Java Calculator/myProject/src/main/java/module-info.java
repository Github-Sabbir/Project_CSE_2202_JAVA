module com.mycompany.myproject {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.mycompany.myproject to javafx.fxml;
    exports com.mycompany.myproject;
}
