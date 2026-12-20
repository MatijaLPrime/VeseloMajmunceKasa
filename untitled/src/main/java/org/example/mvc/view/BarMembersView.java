package org.example.mvc.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import lombok.Getter;
import org.example.mvc.model.Member;

@Getter
public class BarMembersView extends JPanel {
    private final DefaultTableModel membersModel = new DefaultTableModel(
            new Object[]{"ID", "Name", "Role", "Status"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable membersTable = new JTable(membersModel);
    private final JButton backButton = new JButton("Back to Login");

    public BarMembersView() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JLabel title = new JLabel("Bar Members");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        membersTable.setRowHeight(24);
        membersTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        add(new JScrollPane(membersTable), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(backButton);
        add(footer, BorderLayout.SOUTH);
    }

    public void setMembers(List<Member> members) {
        membersModel.setRowCount(0);
        for (Member member : members) {
            membersModel.addRow(new Object[]{
                    member.getId(),
                    member.getName(),
                    member.getRoleLabel(),
                    member.isActive() ? "ACTIVE" : "INACTIVE"
            });
        }
    }
}
