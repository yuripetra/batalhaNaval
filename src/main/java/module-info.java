module com.batalhanaval {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.batalhanaval to javafx.fxml;
    exports com.batalhanaval;
}
