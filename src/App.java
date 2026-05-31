import com.sun.net.httpserver.HttpServer;
import handler.*;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class App {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.setExecutor(Executors.newCachedThreadPool());

        // 인증
        server.createContext("/register",         UserHandler::handleRegister);
        server.createContext("/login",            UserHandler::handleLogin);
        server.createContext("/me",               UserHandler::handleMe);
        server.createContext("/logout",           UserHandler::handleLogout);
        server.createContext("/password/change",  UserHandler::handleChangePassword);

        // 프로필
        server.createContext("/upload",           ProfileHandler::handleUpload);
        server.createContext("/profile",          ProfileHandler::handleGetProfile);

        // 채팅
        server.createContext("/chat/send",        ChatHandler::handleSend);
        server.createContext("/chat/messages",    ChatHandler::handleMessages);
        server.createContext("/chat/stream",      ChatHandler::handleStream);

        // 계좌
        server.createContext("/account/create",   AccountHandler::handleCreate);
        server.createContext("/account/list",     AccountHandler::handleList);
        server.createContext("/account/deposit",  AccountHandler::handleDeposit);
        server.createContext("/account/withdraw", AccountHandler::handleWithdraw);
        server.createContext("/account",          AccountHandler::handleGet);

        // 이체 / 거래내역 / 통계
        server.createContext("/transfer",         TransferHandler::handle);
        server.createContext("/transactions",     TransactionHandler::handle);
        server.createContext("/stats/monthly",    StatsHandler::handleMonthly);
        server.createContext("/stats/daily",      StatsHandler::handleDaily);
        server.createContext("/stats/summary",    StatsHandler::handleSummary);

        // 실시간 알림
        server.createContext("/alert/stream",     AlertHandler::handleStream);
        server.createContext("/alert/list",       AlertHandler::handleList);
        server.createContext("/alert/read",       AlertHandler::handleRead);

        // 적금
        server.createContext("/savings/products", SavingsHandler::handleProducts);
        server.createContext("/savings/join",     SavingsHandler::handleJoin);
        server.createContext("/savings/my",       SavingsHandler::handleMy);
        server.createContext("/savings/deposit",  SavingsHandler::handleDeposit);
        server.createContext("/savings/close",    SavingsHandler::handleClose);

        // 대출
        server.createContext("/loan/products",    LoanHandler::handleProducts);
        server.createContext("/loan/apply",       LoanHandler::handleApply);
        server.createContext("/loan/my",          LoanHandler::handleMy);
        server.createContext("/loan/repay",       LoanHandler::handleRepay);

        // 환율
        server.createContext("/exchange/rates",   ExchangeHandler::handleRates);
        server.createContext("/exchange/convert", ExchangeHandler::handleConvert);
        server.createContext("/exchange/execute", ExchangeHandler::handleExecute);

        // QR 간편 송금
        server.createContext("/qr/generate",      QrHandler::handleGenerate);
        server.createContext("/qr/pay",           QrHandler::handlePay);
        server.createContext("/qr",               QrHandler::handleGet);

        // 정적 파일
        server.createContext("/static/",          StaticHandler::handle);
        server.createContext("/",                 StaticHandler::handle);

        server.start();
        System.out.println("Server started at http://localhost:8080");
    }
}
