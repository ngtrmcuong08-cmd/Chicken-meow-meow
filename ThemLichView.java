package View;

import DAO.LichTrinhDAO;
import Model.LichTrinh;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class ThemLichView extends JFrame {
    private JTextField txtTieuDe;
    private JSpinner spnNgay;
    private JButton btnMoLich;
    private JComboBox<String> cboBatDau, cboKetThuc;
    private JComboBox<DanhMucItem> cboDanhMuc;
    private JButton btnLuu, btnXoa, btnTaiLai;
    private JTable tblLichTrinh;
    private DefaultTableModel model;

    private final SimpleDateFormat dinhDangHienThiNgay = new SimpleDateFormat("dd/MM/yyyy");
    private final SimpleDateFormat dinhDangNgayDB = new SimpleDateFormat("yyyy-MM-dd");

    // Lớp đại diện cho từng mục trong danh sách xổ xuống Danh mục
    private static class DanhMucItem {
        private final int maDM;
        private final String tenDM;

        public DanhMucItem(int maDM, String tenDM) {
            this.maDM = maDM;
            this.tenDM = tenDM;
        }

        public int getMaDM() {
            return maDM;
        }

        @Override
        public String toString() {
            return tenDM;
        }
    }

    public ThemLichView() {
        setTitle("Quản Lý Lịch Trình");
        setSize(1120, 480);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        // 1. Thanh thêm lịch trình nằm ngang ở phía trên
        JPanel pnThem = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        pnThem.setBorder(BorderFactory.createTitledBorder("Thêm lịch trình"));

        txtTieuDe = new JTextField(14);

        // Ngày tháng dạng Ngày -> Tháng -> Năm (có thể tăng/giảm trực tiếp hoặc bấm mở bảng lịch)
        Date ngayMacDinh = layDauNgay(new Date());
        SpinnerDateModel dateModel = new SpinnerDateModel(ngayMacDinh, null, null, Calendar.DAY_OF_MONTH);
        spnNgay = new JSpinner(dateModel);
        JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(spnNgay, "dd/MM/yyyy");
        spnNgay.setEditor(dateEditor);
        ((JSpinner.DefaultEditor) spnNgay.getEditor()).getTextField().setColumns(8);
        btnMoLich = new JButton("Lịch");

        // Danh sách thời gian bắt đầu & kết thúc dạng xổ xuống để chọn
        String[] danhSachGio = taoDanhSachKhungGio(30);
        cboBatDau = new JComboBox<>(danhSachGio);
        cboKetThuc = new JComboBox<>(danhSachGio);
        cboBatDau.setSelectedItem("14:00");
        cboKetThuc.setSelectedItem("16:00");

        // Bảng xổ xuống 5 danh mục cố định
        DanhMucItem[] danhMucItems = {
            new DanhMucItem(1, "Công việc"),
            new DanhMucItem(2, "Học tập"),
            new DanhMucItem(3, "Giải trí"),
            new DanhMucItem(4, "Thể thao"),
            new DanhMucItem(5, "Cá nhân")
        };
        cboDanhMuc = new JComboBox<>(danhMucItems);

        btnLuu = new JButton("Lưu");
        btnXoa = new JButton("Xóa");
        btnTaiLai = new JButton("Tải lại");

        pnThem.add(new JLabel("Tiêu đề:"));
        pnThem.add(txtTieuDe);
        pnThem.add(new JLabel("Ngày:"));
        pnThem.add(spnNgay);
        pnThem.add(btnMoLich);
        pnThem.add(new JLabel("Bắt đầu:"));
        pnThem.add(cboBatDau);
        pnThem.add(new JLabel("Kết thúc:"));
        pnThem.add(cboKetThuc);
        pnThem.add(new JLabel("Danh mục:"));
        pnThem.add(cboDanhMuc);
        pnThem.add(btnLuu);
        pnThem.add(btnXoa);
        pnThem.add(btnTaiLai);

        add(pnThem, BorderLayout.NORTH);

        // 2. Bảng danh sách lịch trình ở giữa
        String[] tenCot = {"Tiêu đề", "Ngày", "Bắt đầu", "Kết thúc", "Danh mục"};
        model = new DefaultTableModel(tenCot, 0);
        tblLichTrinh = new JTable(model);
        add(new JScrollPane(tblLichTrinh), BorderLayout.CENTER);

        // 3. Sự kiện nút bấm
        btnMoLich.addActionListener(e -> moHopThoaiChonLich());
        btnLuu.addActionListener(e -> luuLichTrinh());
        btnXoa.addActionListener(e -> xoaLichTrinhDangChon());
        btnTaiLai.addActionListener(e -> hienThiDanhSach());

        // Nạp dữ liệu ngay khi mở giao diện
        hienThiDanhSach();
    }

    // Chuẩn hóa thời điểm về 00:00:00.000 để so sánh chính xác theo ngày
    private Date layDauNgay(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private boolean laNgayDaQua(Date ngayChon) {
        Date dauNgayChon = layDauNgay(ngayChon);
        Date dauNgayHomNay = layDauNgay(new Date());
        return dauNgayChon.before(dauNgayHomNay);
    }

    private String[] taoDanhSachKhungGio(int buocPhut) {
        int tongSoMoc = (24 * 60) / buocPhut;
        String[] ketQua = new String[tongSoMoc];
        for (int i = 0; i < tongSoMoc; i++) {
            int tongPhut = i * buocPhut;
            int gio = tongPhut / 60;
            int phut = tongPhut % 60;
            ketQua[i] = String.format("%02d:%02d", gio, phut);
        }
        return ketQua;
    }

    private String tenDanhMucTuMa(int maDM) {
        switch (maDM) {
            case 1:
                return "Công việc";
            case 2:
                return "Học tập";
            case 3:
                return "Giải trí";
            case 4:
                return "Thể thao";
            case 5:
                return "Cá nhân";
            default:
                return String.valueOf(maDM);
        }
    }

    private String chuanHoaNgaySangDB(String ngayHienThi) {
        try {
            Date d = dinhDangHienThiNgay.parse(ngayHienThi);
            return dinhDangNgayDB.format(d);
        } catch (ParseException e) {
            return ngayHienThi;
        }
    }

    private String chuanHoaNgayHienThi(String ngayDB) {
        if (ngayDB == null) {
            return "";
        }
        String raw = ngayDB.trim();
        if (raw.length() >= 10) {
            raw = raw.substring(0, 10);
        }
        try {
            Date d = dinhDangNgayDB.parse(raw);
            return dinhDangHienThiNgay.format(d);
        } catch (ParseException e) {
            return ngayDB;
        }
    }

    // Hộp thoại chọn ngày theo dạng lịch tháng
    private void moHopThoaiChonLich() {
        JDialog dialog = new JDialog(this, "Chọn ngày", true);
        dialog.setSize(340, 290);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(6, 6));

        Calendar calHienTai = Calendar.getInstance();
        calHienTai.setTime((Date) spnNgay.getValue());

        JPanel pnDieuHuong = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        JButton btnThangTruoc = new JButton("<");
        JLabel lblThangNam = new JLabel("", SwingConstants.CENTER);
        lblThangNam.setPreferredSize(new Dimension(130, 24));
        JButton btnThangSau = new JButton(">");
        pnDieuHuong.add(btnThangTruoc);
        pnDieuHuong.add(lblThangNam);
        pnDieuHuong.add(btnThangSau);

        JPanel pnLuoiNgay = new JPanel(new GridLayout(7, 7, 3, 3));
        pnLuoiNgay.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));

        Runnable veLaiLich = () -> {
            pnLuoiNgay.removeAll();
            int thang = calHienTai.get(Calendar.MONTH);
            int nam = calHienTai.get(Calendar.YEAR);
            lblThangNam.setText(String.format("Tháng %02d / %d", thang + 1, nam));

            String[] thu = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
            for (String t : thu) {
                JLabel lblThu = new JLabel(t, SwingConstants.CENTER);
                lblThu.setFont(lblThu.getFont().deriveFont(Font.BOLD));
                pnLuoiNgay.add(lblThu);
            }

            Calendar dauThang = (Calendar) calHienTai.clone();
            dauThang.set(Calendar.DAY_OF_MONTH, 1);

            int viTriBatDau = (dauThang.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            int soNgayTrongThang = dauThang.getActualMaximum(Calendar.DAY_OF_MONTH);

            for (int i = 0; i < viTriBatDau; i++) {
                pnLuoiNgay.add(new JLabel(""));
            }

            for (int ngay = 1; ngay <= soNgayTrongThang; ngay++) {
                final int ngayChon = ngay;
                JButton btnNgay = new JButton(String.valueOf(ngay));
                btnNgay.setMargin(new Insets(2, 2, 2, 2));
                btnNgay.addActionListener(ev -> {
                    Calendar daChon = (Calendar) calHienTai.clone();
                    daChon.set(Calendar.DAY_OF_MONTH, ngayChon);
                    spnNgay.setValue(daChon.getTime());
                    dialog.dispose();
                });
                pnLuoiNgay.add(btnNgay);
            }

            int tongOTrongLuoi = 42;
            int daThem = viTriBatDau + soNgayTrongThang;
            for (int i = daThem; i < tongOTrongLuoi; i++) {
                pnLuoiNgay.add(new JLabel(""));
            }

            pnLuoiNgay.revalidate();
            pnLuoiNgay.repaint();
        };

        btnThangTruoc.addActionListener(ev -> {
            calHienTai.add(Calendar.MONTH, -1);
            veLaiLich.run();
        });

        btnThangSau.addActionListener(ev -> {
            calHienTai.add(Calendar.MONTH, 1);
            veLaiLich.run();
        });

        veLaiLich.run();
        dialog.add(pnDieuHuong, BorderLayout.NORTH);
        dialog.add(pnLuoiNgay, BorderLayout.CENTER);
        dialog.setVisible(true);
    }

    private void luuLichTrinh() {
        String tieuDe = txtTieuDe.getText().trim();
        Date ngayChon = (Date) spnNgay.getValue();
        String batDau = String.valueOf(cboBatDau.getSelectedItem());
        String ketThuc = String.valueOf(cboKetThuc.getSelectedItem());
        DanhMucItem danhMucChon = (DanhMucItem) cboDanhMuc.getSelectedItem();

        if (tieuDe.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Bạn chưa nhập tiêu đề!");
            return;
        }

        if (laNgayDaQua(ngayChon)) {
            JOptionPane.showMessageDialog(this, "Hãy nhập lại ngày!");
            return;
        }

        if (batDau.compareTo(ketThuc) >= 0) {
            JOptionPane.showMessageDialog(this, "Giờ kết thúc phải sau giờ bắt đầu!");
            return;
        }

        String ngayDB = dinhDangNgayDB.format(ngayChon);
        int maDM = danhMucChon != null ? danhMucChon.getMaDM() : 1;

        LichTrinh lt = new LichTrinh(tieuDe, ngayDB, batDau, ketThuc, maDM);
        LichTrinhDAO dao = new LichTrinhDAO();

        if (dao.themLichTrinh(lt)) {
            JOptionPane.showMessageDialog(this, "Lưu thành công!");
            txtTieuDe.setText("");
            hienThiDanhSach();
        } else {
            JOptionPane.showMessageDialog(this, "Lưu thất bại!");
        }
    }

    private void xoaLichTrinhDangChon() {
        int dongChon = tblLichTrinh.getSelectedRow();

        if (dongChon < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một lịch trình trên bảng để xóa!");
            return;
        }

        String tieuDe = String.valueOf(model.getValueAt(dongChon, 0));
        String ngayHienThi = String.valueOf(model.getValueAt(dongChon, 1));
        String batDau = String.valueOf(model.getValueAt(dongChon, 2));
        String ketThuc = String.valueOf(model.getValueAt(dongChon, 3));

        int xacNhan = JOptionPane.showConfirmDialog(
            this,
            "Bạn có chắc muốn xóa lịch trình \"" + tieuDe + "\" không?",
            "Xác nhận xóa",
            JOptionPane.YES_NO_OPTION
        );

        if (xacNhan != JOptionPane.YES_OPTION) {
            return;
        }

        String ngayDB = chuanHoaNgaySangDB(ngayHienThi);
        LichTrinhDAO dao = new LichTrinhDAO();
        if (dao.xoaLichTrinh(tieuDe, ngayDB, batDau, ketThuc)) {
            JOptionPane.showMessageDialog(this, "Xóa thành công!");
            hienThiDanhSach();
        } else {
            JOptionPane.showMessageDialog(this, "Xóa thất bại!");
        }
    }

    private void hienThiDanhSach() {
        model.setRowCount(0);
        LichTrinhDAO dao = new LichTrinhDAO();
        List<LichTrinh> danhSach = dao.layTatCaLichTrinh();

        for (LichTrinh lt : danhSach) {
            model.addRow(new Object[]{
                lt.getTieuDe(),
                chuanHoaNgayHienThi(lt.getNgay()),
                lt.getGioBatDau(),
                lt.getGioKetThuc(),
                tenDanhMucTuMa(lt.getMaDM())
            });
        }
    }

     //public static void main(String[] args) {
       // SwingUtilities.invokeLater(() -> new ThemLichView().setVisible(true));
    //}
}