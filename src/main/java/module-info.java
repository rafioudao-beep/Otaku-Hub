module com.otakuhub {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.otakuhub to javafx.fxml;
    exports com.otakuhub;
}
