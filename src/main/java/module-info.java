module com.sommeo {
    requires java.net.http;
    requires java.prefs;
    requires javafx.controls;
    requires javafx.fxml;

    exports com.sommeo;
    opens com.sommeo to javafx.fxml;
}
