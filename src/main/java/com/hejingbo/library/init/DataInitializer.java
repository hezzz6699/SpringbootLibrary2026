package com.hejingbo.library.init;

import com.hejingbo.library.entity.Admin;
import com.hejingbo.library.entity.Book;
import com.hejingbo.library.entity.BookCopy;
import com.hejingbo.library.entity.Loan;
import com.hejingbo.library.entity.Notification;
import com.hejingbo.library.entity.Operator;
import com.hejingbo.library.entity.Reservation;
import com.hejingbo.library.entity.Student;
import com.hejingbo.library.entity.Teacher;
import com.hejingbo.library.entity.User;
import com.hejingbo.library.repository.BookRepository;
import com.hejingbo.library.repository.LoanRepository;
import com.hejingbo.library.repository.NotificationRepository;
import com.hejingbo.library.repository.ReservationRepository;
import com.hejingbo.library.repository.UserRepository;
import com.hejingbo.library.service.UserFactory;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 首次启动时初始化演示数据。账号、图书、借阅、预约和消息均可直接用于演示。
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final LoanRepository loanRepository;
    private final ReservationRepository reservationRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserFactory userFactory;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("数据库已有数据，跳过初始化");
            return;
        }
        log.info("开始初始化图书馆演示数据...");

        User admin = createUser("ADMIN", "系统管理员", "13800000000", "admin123",
                "计算机科学与技术", null, null, null, 9, LocalDate.of(2024, 9, 1));
        User operator = createUser("OPERATOR", "李静", "13800000001", "operator123",
                "图书馆学", null, null, null, null, null);
        User student = createUser("STUDENT", "张雨桐", "13800000002", "student123",
                "计算机科学与技术", "2024级", "计算机学院", null, null, null);
        User student2 = createUser("STUDENT", "李昊", "13800000003", "student123",
                "软件工程", "2023级", "软件学院", null, null, null);
        User student3 = createUser("STUDENT", "陈思远", "13800000004", "student123",
                "人工智能", "2024级", "人工智能学院", null, null, null);
        User teacher = createUser("TEACHER", "王建国", "13800000005", "teacher123",
                "计算机科学与技术", null, null, "教授", null, null);
        createUser("STUDENT", "林小满", "13800000006", "student123",
                "汉语言文学", "2022级", "文学院", null, null, null);
        createUser("STUDENT", "周子墨", "13800000007", "student123",
                "数字媒体艺术", "2023级", "艺术学院", null, null, null);
        createUser("TEACHER", "赵慧敏", "13800000008", "teacher123",
                "经济学", null, null, "副教授", null, null);

        List<Book> books = new ArrayList<>();
        books.add(book("三体", "刘慈欣", "科幻", "重庆出版社", 30, 68.0, 4,
                "地球文明向宇宙发出的第一声啼鸣，以及由此引发的波澜壮阔的星际史诗。", 1));
        books.add(book("活着", "余华", "文学", "作家出版社", 30, 45.0, 3,
                "以福贵的一生，讲述人在时代洪流中的坚韧与温情。", 2));
        books.add(book("百年孤独", "加西亚·马尔克斯", "文学", "南海出版公司", 60, 55.0, 2,
                "布恩迪亚家族七代人的传奇故事，魔幻现实主义文学代表作。", 3));
        books.add(book("深入理解计算机系统", "Randal E. Bryant", "计算机", "机械工业出版社", 60, 139.0, 3,
                "从程序员视角理解计算机系统，连接硬件与软件的重要桥梁。", 4));
        books.add(book("算法导论", "Thomas H. Cormen", "计算机", "机械工业出版社", 60, 128.0, 2,
                "算法领域的经典教材，覆盖排序、图论、动态规划等核心主题。", 5));
        books.add(book("明朝那些事儿", "当年明月", "历史", "浙江人民出版社", 30, 358.0, 1,
                "用通俗幽默的笔法讲述明朝三百年历史。", 6));
        books.add(book("人类简史", "尤瓦尔·赫拉利", "历史", "中信出版社", 30, 68.0, 2,
                "从认知革命到科学革命，重新审视智人的历史。", 7));
        books.add(book("经济学原理", "曼昆", "经济", "北京大学出版社", 60, 88.0, 2,
                "经济学入门经典，以十大原理串联微观与宏观经济学。", 8));
        books.add(book("时间简史", "史蒂芬·霍金", "科学", "湖南科学技术出版社", 30, 45.0, 2,
                "从大爆炸到黑洞，探索宇宙的起源与命运。", 9));
        books.add(book("艺术的故事", "贡布里希", "艺术", "广西美术出版社", 60, 280.0, 1,
                "全球艺术史经典入门读物，讲述从洞穴壁画到现代艺术的演进。", 10));
        books.add(book("围城", "钱钟书", "文学", "人民文学出版社", 30, 39.0, 2,
                "婚姻是一座围城，城外的人想进去，城里的人想出来。", 11));
        books.add(book("代码整洁之道", "Robert C. Martin", "计算机", "人民邮电出版社", 60, 59.0, 2,
                "如何写出可读、可维护、经得起时间考验的代码。", 12));
        books.add(book("中国通史", "吕思勉", "历史", "中华书局", 60, 98.0, 1,
                "吕思勉先生的中国通史经典著作。", 13));
        books.add(book("资本论", "卡尔·马克思", "经济", "人民出版社", 60, 128.0, 1,
                "政治经济学经典著作，分析资本主义生产方式。", 14));
        books.add(book("宇宙的琴弦", "布莱恩·格林", "科学", "湖南科学技术出版社", 30, 55.0, 1,
                "弦理论科普经典，探索宇宙最深层的结构。", 15));
        books.add(book("设计中的设计", "原研哉", "艺术", "山东人民出版社", 30, 78.0, 1,
                "从日常出发，重新发现设计的本质。", 16));
        books.add(book("平凡的世界", "路遥", "文学", "北京十月文艺出版社", 30, 108.0, 2,
                "普通人在大时代中自强不息的奋斗史诗。", 17));
        books.add(book("Spring Boot 实战", "Craig Walls", "计算机", "人民邮电出版社", 60, 89.0, 3,
                "Spring Boot 应用开发实战指南，覆盖 Web、数据访问与测试。", 18));
        bookRepository.saveAll(books);

        // 历史借阅记录：用于统计图和热门图书
        seedReturnedLoan(books.get(0), 0, student, 140, 110, 105);
        seedReturnedLoan(books.get(1), 0, student2, 120, 90, 88);
        seedReturnedLoan(books.get(3), 0, student3, 100, 70, 65);
        seedReturnedLoan(books.get(4), 0, teacher, 90, 60, 58);
        seedReturnedLoan(books.get(0), 1, teacher, 75, 45, 40);
        seedReturnedLoan(books.get(5), 0, student, 60, 30, 28);
        seedReturnedLoan(books.get(7), 0, student2, 45, 15, 12);
        seedReturnedLoan(books.get(11), 0, student3, 30, 0, -2);
        seedReturnedLoan(books.get(1), 1, student3, 20, -10, -12);

        // 正在借阅：其中一条已超期
        BookCopy sanTiCopy = books.get(0).getBookCopies().get(0);
        seedActiveLoan(books.get(0), sanTiCopy, student, 10, 20, Loan.STATUS_BORROWED, false);
        BookCopy csappCopy = books.get(3).getBookCopies().get(0);
        seedActiveLoan(books.get(3), csappCopy, student2, 40, -3, Loan.STATUS_OVERDUE, true);
        BookCopy algorithmCopy = books.get(4).getBookCopies().get(0);
        seedActiveLoan(books.get(4), algorithmCopy, teacher, 5, 55, Loan.STATUS_BORROWED, false);
        BookCopy mingCopy = books.get(5).getBookCopies().get(0);
        seedActiveLoan(books.get(5), mingCopy, student3, 15, 15, Loan.STATUS_BORROWED, false);

        // 艺术的故事：副本已锁定给预约读者，演示“预约到书”状态
        Book artBook = books.get(9);
        BookCopy artCopy = artBook.getBookCopies().get(0);
        Reservation ready = new Reservation();
        ready.setBook(artBook);
        ready.setUser(student);
        ready.setReserveTime(LocalDateTime.now().minusHours(6));
        ready.setReadyTime(LocalDateTime.now().minusHours(2));
        ready.setExpireTime(LocalDateTime.now().plusHours(46));
        ready.setStatus(Reservation.STATUS_READY);
        ready.setNotified(true);
        reservationRepository.save(ready);
        artCopy.setReservedFor(student);
        artCopy.setReservedAt(LocalDateTime.now().minusHours(2));

        // 明朝那些事儿：唯一副本已借出，两位读者排队预约
        Book mingBook = books.get(5);
        createWaitingReservation(mingBook, student2, LocalDateTime.now().minusHours(5));
        createWaitingReservation(mingBook, teacher, LocalDateTime.now().minusHours(3));

        for (Book book : books) {
            recalculate(book);
            bookRepository.save(book);
        }

        notificationRepository.save(notification(admin, "欢迎使用图书馆管理系统",
                "演示数据已初始化。你可以在图书管理中维护馆藏，在操作日志中查看 AOP 记录。",
                "SYSTEM", "#/dashboard"));
        notificationRepository.save(notification(student, "预约到书通知",
                "你预约的《艺术的故事》已到馆，请在 48 小时内到馆借阅。",
                "RESERVATION", "#/reservations"));
        notificationRepository.save(notification(student2, "预约成功",
                "《明朝那些事儿》已加入预约队列，当前排在第 1 位。",
                "RESERVATION", "#/reservations"));

        log.info("演示数据初始化完成：{} 个用户，{} 本图书", userRepository.count(), bookRepository.count());
    }

    private User createUser(String role, String name, String phone, String password, String major,
                            String grade, String college, String title,
                            Integer permissionLevel, LocalDate entryTime) {
        User user = userFactory.create(role);
        user.setName(name);
        user.setPhone(phone);
        user.setRole(role);
        user.setPassword(passwordEncoder.encode(password));
        user.setEnabled(true);
        userFactory.applyRoleFields(user, major, grade, college, title, "一楼借阅区", "图书管理员",
                permissionLevel, entryTime);
        if ("ADMIN".equals(role)) {
            ((Admin) user).setPermissionLevel(9);
            ((Admin) user).setEntryTime(entryTime);
        } else if ("OPERATOR".equals(role)) {
            ((Operator) user).setArea("一楼借阅区");
            ((Operator) user).setDuty("图书管理员");
        } else if ("STUDENT".equals(role)) {
            ((Student) user).setGrade(grade);
            ((Student) user).setCollege(college);
        } else if ("TEACHER".equals(role)) {
            ((Teacher) user).setCollege(college);
            ((Teacher) user).setTitle(title);
        }
        return userRepository.save(user);
    }

    private Book book(String title, String author, String type, String publisher, int days,
                      double price, int copies, String introduction, int coverIndex) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setType(type);
        book.setPublisher(publisher);
        book.setDays(days);
        book.setPrice(price);
        book.setStatus(Book.STATUS_NORMAL);
        book.setIntroduction(introduction);
        book.setCoverUrl(String.format("/assets/covers/book-%02d.svg", coverIndex));
        book.setStock(copies);
        book.setTotalCopies(copies);
        for (int i = 0; i < copies; i++) {
            BookCopy copy = new BookCopy();
            copy.setCopyCode("BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            copy.setBorrowed(false);
            book.addCopy(copy);
        }
        return book;
    }

    private void seedReturnedLoan(Book book, int copyIndex, User user,
                                  int borrowDaysAgo, int dueDaysAgo, int returnDaysAgo) {
        Loan loan = new Loan();
        loan.setBookCopy(book.getBookCopies().get(copyIndex));
        loan.setUser(user);
        loan.setBorrowDate(LocalDateTime.now().minusDays(borrowDaysAgo));
        loan.setDueDate(LocalDateTime.now().minusDays(dueDaysAgo));
        loan.setReturnDate(LocalDateTime.now().minusDays(returnDaysAgo));
        loan.setStatus(Loan.STATUS_RETURNED);
        loan.setOverdueNotified(true);
        loanRepository.save(loan);
    }

    private void seedActiveLoan(Book book, BookCopy copy, User user,
                                int borrowDaysAgo, int dueDaysFromNow, String status, boolean notified) {
        copy.setBorrowed(true);
        copy.setReservedFor(null);
        copy.setReservedAt(null);
        Loan loan = new Loan();
        loan.setBookCopy(copy);
        loan.setUser(user);
        loan.setBorrowDate(LocalDateTime.now().minusDays(borrowDaysAgo));
        loan.setDueDate(LocalDateTime.now().plusDays(dueDaysFromNow));
        loan.setStatus(status);
        loan.setOverdueNotified(notified);
        loanRepository.save(loan);
    }

    private void createWaitingReservation(Book book, User user, LocalDateTime time) {
        Reservation reservation = new Reservation();
        reservation.setBook(book);
        reservation.setUser(user);
        reservation.setReserveTime(time);
        reservation.setStatus(Reservation.STATUS_WAITING);
        reservation.setNotified(false);
        reservationRepository.save(reservation);
    }

    private Notification notification(User user, String title, String content, String type, String link) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setType(type);
        notification.setLink(link);
        notification.setReadFlag(false);
        return notification;
    }

    private void recalculate(Book book) {
        long available = book.getBookCopies().stream()
                .filter(copy -> !copy.isBorrowed() && copy.getReservedFor() == null)
                .count();
        book.setStock((int) available);
        book.setTotalCopies(book.getBookCopies().size());
    }
}
