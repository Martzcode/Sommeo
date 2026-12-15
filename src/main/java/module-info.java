module com.sommeo {
    requires javafx.controls;
    requires javafx.fxml;

    exports com.sommeo;
    opens com.sommeo to javafx.fxml;
}
