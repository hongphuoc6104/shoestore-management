package com.shoestore.ui.dialog;

import com.formdev.flatlaf.FlatClientProperties;
import com.shoestore.dao.UserDao;
import com.shoestore.model.User;
import com.shoestore.ui.component.ActionToolbar;
import com.shoestore.ui.component.TealHeaderPanel;
import com.shoestore.ui.component.VectorIcons;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class CustomerRegisterDialog extends JDialog {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{3,32}$");

    private final JTextField fullNameField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField addressField = new JTextField();
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmPasswordField = new JPasswordField();
    private final JLabel feedbackLabel = new JLabel(" ");

    public CustomerRegisterDialog(Window owner, Consumer<User> onRegistered) {
        super(owner, "Đăng ký tài khoản khách hàng", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setResizable(false);
        setLayout(new BorderLayout());

        TealHeaderPanel container = new TealHeaderPanel(
                "Đăng ký tài khoản thành viên Shoe Perks",
                new MigLayout("fillx, insets 0, gapy 8", "[136!][310!,fill,grow]", "")
        );
        container.setBodyPadding(16, 20, 16, 20);

        JLabel introLabel = new JLabel("Tạo tài khoản mua sắm trực tuyến để đặt giày và theo dõi đơn hàng.");
        introLabel.setFont(UiFonts.regular(13f));
        introLabel.setForeground(UiColors.TEXT_MUTED);
        container.getBodyPanel().add(introLabel, "span 2, gapbottom 4, wrap");

        fullNameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập họ và tên người nhận");
        phoneField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Ví dụ: 0901234567");
        addressField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Số nhà, đường, phường xã, quận huyện, tỉnh thành");
        usernameField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Tên đăng nhập viết liền không dấu");
        usernameField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.customerIcon(15, UiColors.TEXT_MUTED));
        passwordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Ít nhất 6 ký tự");
        passwordField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.lockIcon(15, UiColors.TEXT_MUTED));
        passwordField.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");
        confirmPasswordField.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Nhập lại mật khẩu");
        confirmPasswordField.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, VectorIcons.lockIcon(15, UiColors.TEXT_MUTED));
        confirmPasswordField.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");

        addFormRow(container.getBodyPanel(), "Họ và tên:", fullNameField);
        addFormRow(container.getBodyPanel(), "Số điện thoại:", phoneField);
        addFormRow(container.getBodyPanel(), "Địa chỉ nhận hàng:", addressField);
        addFormRow(container.getBodyPanel(), "Tên đăng nhập:", usernameField);
        addFormRow(container.getBodyPanel(), "Mật khẩu:", passwordField);
        addFormRow(container.getBodyPanel(), "Xác nhận mật khẩu:", confirmPasswordField);

        feedbackLabel.setFont(UiFonts.regular(12.5f));
        feedbackLabel.setForeground(UiColors.STATUS_URGENT);
        container.getBodyPanel().add(feedbackLabel, "span 2, growx, gaptop 2, wrap");

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonBar.setOpaque(false);
        buttonBar.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        JButton cancelButton = new JButton("Đóng");
        ActionToolbar.styleSecondaryButton(cancelButton);
        cancelButton.addActionListener(e -> dispose());

        JButton submitButton = new JButton("Đăng ký & Mua sắm", VectorIcons.plusIcon(15, Color.WHITE));
        ActionToolbar.stylePrimaryButton(submitButton);

        Runnable registerAction = () -> handleRegister(onRegistered);
        submitButton.addActionListener(e -> registerAction.run());
        fullNameField.addActionListener(e -> phoneField.requestFocusInWindow());
        phoneField.addActionListener(e -> addressField.requestFocusInWindow());
        addressField.addActionListener(e -> usernameField.requestFocusInWindow());
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> confirmPasswordField.requestFocusInWindow());
        confirmPasswordField.addActionListener(e -> registerAction.run());

        buttonBar.add(cancelButton);
        buttonBar.add(submitButton);
        container.getBodyPanel().add(buttonBar, "span 2, growx");

        add(container, BorderLayout.CENTER);
        getRootPane().setDefaultButton(submitButton);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        setMinimumSize(new Dimension(500, 420));
        pack();
        setLocationRelativeTo(owner);
    }

    private void addFormRow(JPanel body, String labelText, JTextField field) {
        JLabel label = new JLabel(labelText);
        label.setFont(UiFonts.medium(12.5f));
        label.setForeground(UiColors.TEXT_PRIMARY);
        field.setFont(UiFonts.regular(13.5f));
        field.setForeground(UiColors.TEXT_PRIMARY);
        body.add(label, "aligny center");
        body.add(field, "h 36!, growx, wrap");
    }

    private void handleRegister(Consumer<User> onRegistered) {
        String fullName = fullNameField.getText().trim();
        String phone = phoneField.getText().trim();
        String address = addressField.getText().trim();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());

        if (fullName.isEmpty() || phone.isEmpty() || address.isEmpty()
                || username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            feedbackLabel.setText("Vui lòng nhập đầy đủ tất cả thông tin bắt buộc.");
            return;
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            feedbackLabel.setText("Tên đăng nhập gồm 3 đến 32 ký tự chữ không dấu, số, dấu chấm hoặc gạch dưới.");
            usernameField.requestFocusInWindow();
            return;
        }
        if (password.length() < 6) {
            feedbackLabel.setText("Mật khẩu phải có ít nhất 6 ký tự.");
            passwordField.requestFocusInWindow();
            return;
        }
        if (!password.equals(confirmPassword)) {
            feedbackLabel.setText("Mật khẩu xác nhận không khớp.");
            confirmPasswordField.requestFocusInWindow();
            return;
        }

        try {
            User registered = UserDao.registerCustomerAccount(username, password, fullName, phone, address);
            feedbackLabel.setText(" ");
            JOptionPane.showMessageDialog(
                    this,
                    "Đăng ký tài khoản thành công!\nChào mừng " + fullName + " đến với Shoe Carnival VN.",
                    "Đăng ký thành công",
                    JOptionPane.INFORMATION_MESSAGE
            );
            dispose();
            if (onRegistered != null) {
                onRegistered.accept(registered);
            }
        } catch (RuntimeException exception) {
            feedbackLabel.setText(exception.getMessage());
        }
    }
}
