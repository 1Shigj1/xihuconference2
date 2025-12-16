package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.dto.PosterRequest;
import cn.edu.zjut.xihuconference.entity.Activity;
import cn.edu.zjut.xihuconference.entity.LiveReplay;
import cn.edu.zjut.xihuconference.service.ActivityService;
import cn.edu.zjut.xihuconference.service.LiveReplayService;
import cn.edu.zjut.xihuconference.service.PosterService;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * 海报生成服务实现
 */
@Service
public class PosterServiceImpl implements PosterService {

    @Autowired
    private ActivityService activityService;

    @Autowired
    private LiveReplayService liveReplayService;

    @Value("${minio.endpoint:http://localhost:9000}")
    private String minioEndpoint;

    @Value("${minio.bucket-name:xihuconference}")
    private String bucketName;

    // 海报保存路径
    private static final String POSTER_DIR = "posters";
    private static final int POSTER_WIDTH = 750;
    private static final int POSTER_HEIGHT = 1334;
    private static final int QR_SIZE = 200;

    @Override
    public String generatePoster(PosterRequest request) {
        try {
            String title = "";
            String coverUrl = "";
            String qrCodeUrl = "";

            // 获取目标信息
            if ("ACTIVITY".equals(request.getTargetType())) {
                Activity activity = activityService.getById(request.getTargetId());
                if (activity == null) {
                    throw new RuntimeException("活动不存在");
                }
                title = activity.getTitle();
                coverUrl = activity.getCoverImage();
                qrCodeUrl = "http://localhost:8088/api/activity/" + activity.getId();
            } else if ("LIVE".equals(request.getTargetType())) {
                LiveReplay live = liveReplayService.getById(request.getTargetId());
                if (live == null) {
                    throw new RuntimeException("直播不存在");
                }
                title = live.getTitle();
                coverUrl = live.getCoverImg();
                qrCodeUrl = "http://localhost:8088/api/live/" + live.getId();
            } else {
                throw new RuntimeException("不支持的类型");
            }

            // 创建海报
            BufferedImage poster = createPoster(title, coverUrl, qrCodeUrl);

            // 保存海报
            String fileName = request.getTargetType().toLowerCase() + "_" + request.getTargetId() + "_" + System.currentTimeMillis() + ".png";
            String posterPath = savePoster(poster, fileName);

            return posterPath;
        } catch (Exception e) {
            throw new RuntimeException("生成海报失败: " + e.getMessage(), e);
        }
    }

    /**
     * 创建海报图片
     */
    private BufferedImage createPoster(String title, String coverUrl, String qrCodeUrl) throws Exception {
        // 创建画布
        BufferedImage poster = new BufferedImage(POSTER_WIDTH, POSTER_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = poster.createGraphics();

        // 抗锯齿
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 背景色
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, POSTER_WIDTH, POSTER_HEIGHT);

        // 绘制封面图（如果有）
        int coverHeight = 500;
        if (coverUrl != null && !coverUrl.isEmpty()) {
            try {
                BufferedImage cover = loadImage(coverUrl);
                if (cover != null) {
                    // 等比缩放并居中裁剪
                    BufferedImage scaledCover = scaleAndCropImage(cover, POSTER_WIDTH, coverHeight);
                    g.drawImage(scaledCover, 0, 0, null);
                }
            } catch (Exception e) {
                // 封面加载失败，使用默认背景
                g.setColor(new Color(245, 245, 245));
                g.fillRect(0, 0, POSTER_WIDTH, coverHeight);
            }
        } else {
            // 无封面，使用渐变背景
            GradientPaint gradient = new GradientPaint(0, 0, new Color(66, 133, 244), 0, coverHeight, new Color(33, 150, 243));
            g.setPaint(gradient);
            g.fillRect(0, 0, POSTER_WIDTH, coverHeight);
        }

        // 绘制标题
        int titleY = coverHeight + 60;
        drawTitle(g, title, 50, titleY, POSTER_WIDTH - 100);

        // 绘制二维码
        BufferedImage qrCode = generateQRCode(qrCodeUrl, QR_SIZE);
        int qrX = (POSTER_WIDTH - QR_SIZE) / 2;
        int qrY = POSTER_HEIGHT - QR_SIZE - 150;
        g.drawImage(qrCode, qrX, qrY, null);

        // 绘制提示文字
        g.setColor(Color.GRAY);
        g.setFont(new Font("微软雅黑", Font.PLAIN, 24));
        String tip = "扫码查看详情";
        FontMetrics fm = g.getFontMetrics();
        int tipWidth = fm.stringWidth(tip);
        g.drawString(tip, (POSTER_WIDTH - tipWidth) / 2, qrY + QR_SIZE + 50);

        // 绘制底部品牌信息
        g.setColor(new Color(150, 150, 150));
        g.setFont(new Font("微软雅黑", Font.PLAIN, 20));
        String brand = "西湖论剑·数字安全大会";
        int brandWidth = fm.stringWidth(brand);
        g.drawString(brand, (POSTER_WIDTH - brandWidth) / 2, POSTER_HEIGHT - 50);

        g.dispose();
        return poster;
    }

    /**
     * 绘制标题（支持多行）
     */
    private void drawTitle(Graphics2D g, String title, int x, int y, int maxWidth) {
        g.setColor(Color.BLACK);
        g.setFont(new Font("微软雅黑", Font.BOLD, 36));
        FontMetrics fm = g.getFontMetrics();

        // 文字换行
        String[] lines = wrapText(title, fm, maxWidth);
        int lineHeight = fm.getHeight();

        for (int i = 0; i < lines.length && i < 3; i++) { // 最多3行
            g.drawString(lines[i], x, y + i * lineHeight);
        }
    }

    /**
     * 文字换行
     */
    private String[] wrapText(String text, FontMetrics fm, int maxWidth) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();

        for (char c : text.toCharArray()) {
            String testLine = line.toString() + c;
            if (fm.stringWidth(testLine) > maxWidth) {
                lines.add(line.toString());
                line = new StringBuilder(String.valueOf(c));
            } else {
                line.append(c);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }

        return lines.toArray(new String[0]);
    }

    /**
     * 生成二维码
     */
    private BufferedImage generateQRCode(String content, int size) throws Exception {
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);

        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(content, BarcodeFormat.QR_CODE, size, size, hints);

        return MatrixToImageWriter.toBufferedImage(bitMatrix);
    }

    /**
     * 加载图片
     */
    private BufferedImage loadImage(String imageUrl) throws IOException {
        if (imageUrl.startsWith("http")) {
            return ImageIO.read(new URL(imageUrl));
        } else {
            return ImageIO.read(new File(imageUrl));
        }
    }

    /**
     * 缩放并裁剪图片
     */
    private BufferedImage scaleAndCropImage(BufferedImage original, int targetWidth, int targetHeight) {
        int originalWidth = original.getWidth();
        int originalHeight = original.getHeight();

        // 计算缩放比例（保证填满目标区域）
        double scaleX = (double) targetWidth / originalWidth;
        double scaleY = (double) targetHeight / originalHeight;
        double scale = Math.max(scaleX, scaleY);

        int scaledWidth = (int) (originalWidth * scale);
        int scaledHeight = (int) (originalHeight * scale);

        // 缩放
        Image scaledImage = original.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
        BufferedImage scaledBuffered = new BufferedImage(scaledWidth, scaledHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scaledBuffered.createGraphics();
        g.drawImage(scaledImage, 0, 0, null);
        g.dispose();

        // 居中裁剪
        int x = (scaledWidth - targetWidth) / 2;
        int y = (scaledHeight - targetHeight) / 2;
        return scaledBuffered.getSubimage(x, y, targetWidth, targetHeight);
    }

    /**
     * 保存海报到本地或MinIO
     */
    private String savePoster(BufferedImage poster, String fileName) throws IOException {
        // 创建本地目录
        Path posterDir = Paths.get(POSTER_DIR);
        if (!Files.exists(posterDir)) {
            Files.createDirectories(posterDir);
        }

        // 保存到本地
        Path posterPath = posterDir.resolve(fileName);
        File outputFile = posterPath.toFile();
        ImageIO.write(poster, "PNG", outputFile);

        // 返回访问URL（实际应上传到MinIO并返回公网URL）
        return minioEndpoint + "/" + bucketName + "/" + POSTER_DIR + "/" + fileName;
    }
}
