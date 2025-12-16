/*
 Navicat Premium Dump SQL

 Source Server         : mysql1
 Source Server Type    : MySQL
 Source Server Version : 80040 (8.0.40)
 Source Host           : localhost:3306
 Source Schema         : xihuconferencedb

 Target Server Type    : MySQL
 Target Server Version : 80040 (8.0.40)
 File Encoding         : 65001

 Date: 10/12/2025 19:53:47
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for activities
-- ----------------------------
DROP TABLE IF EXISTS `activities`;
CREATE TABLE `activities`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '活动主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '活动标题',
  `cover_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图URL',
  `description` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '活动详情(富文本)',
  `category` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '分类(EXPO, FORUM, WORKSHOP)',
  `has_checkin` tinyint(1) NULL DEFAULT 0 COMMENT '是否需打卡(0=否, 1=是)',
  `start_time` datetime NULL DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime NULL DEFAULT NULL COMMENT '结束时间',
  `is_paid` tinyint(1) NULL DEFAULT 0 COMMENT '是否收费(0=免费, 1=收费)',
  `price` decimal(10, 2) NULL DEFAULT 0.00 COMMENT '门票价格',
  `max_participants` int NULL DEFAULT NULL COMMENT '最大参与人数(NULL表示不限制)',
  `status` int NULL DEFAULT 1 COMMENT '状态(1=报名, 2=进行, 3=结束)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_activities_conf`(`conference_id` ASC) USING BTREE,
  CONSTRAINT `fk_activities_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '精彩活动表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of activities
-- ----------------------------
INSERT INTO `activities` VALUES (1, 1, '西湖论剑·网络安全特训营1', 'http://localhost:9000/xihu-conference/activities/ciso-meeting.png', '<p>面向企业安全人员的实战化<strong>攻防演练特训</strong>。嘻嘻嘻</p>', 'TRAINING', 1, '2025-12-17 09:00:00', '2025-12-26 19:00:00', 0, 0.00, 501, 1, '2025-11-26 10:33:26');
INSERT INTO `activities` VALUES (2, 1, '线下展商打卡活动', 'http://localhost:9000/xihu-conference/activities/hacker-salon.png', '<p>参观所有展位并完成打卡，即可领取精美周边一份。</p>', 'EXPO', 1, '2025-05-10 09:00:00', '2025-05-11 16:00:00', 0, 0.00, 450, 2, '2025-11-26 10:33:26');

-- ----------------------------
-- Table structure for activity_participations
-- ----------------------------
DROP TABLE IF EXISTS `activity_participations`;
CREATE TABLE `activity_participations`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录主键ID',
  `user_id` bigint NOT NULL COMMENT '参与用户ID',
  `activity_id` bigint NOT NULL COMMENT '参与活动ID',
  `source_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'WEB' COMMENT '来源(WEB, MP)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '参与时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_part_user`(`user_id` ASC) USING BTREE,
  INDEX `fk_part_act`(`activity_id` ASC) USING BTREE,
  CONSTRAINT `fk_part_act` FOREIGN KEY (`activity_id`) REFERENCES `activities` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_part_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '活动参与记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of activity_participations
-- ----------------------------
INSERT INTO `activity_participations` VALUES (1, 1, 2, 'WEB', '2025-12-08 14:54:35');

-- ----------------------------
-- Table structure for agenda_item_guests
-- ----------------------------
DROP TABLE IF EXISTS `agenda_item_guests`;
CREATE TABLE `agenda_item_guests`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `item_id` bigint NOT NULL COMMENT '关联日程细项ID',
  `guest_id` bigint NOT NULL COMMENT '关联嘉宾ID',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_aig_item`(`item_id` ASC) USING BTREE,
  INDEX `fk_aig_guest`(`guest_id` ASC) USING BTREE,
  CONSTRAINT `fk_aig_guest` FOREIGN KEY (`guest_id`) REFERENCES `guests` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_aig_item` FOREIGN KEY (`item_id`) REFERENCES `agenda_items` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 9 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '日程嘉宾关联表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of agenda_item_guests
-- ----------------------------
INSERT INTO `agenda_item_guests` VALUES (2, 5, 6);
INSERT INTO `agenda_item_guests` VALUES (4, 2, 1);
INSERT INTO `agenda_item_guests` VALUES (5, 6, 1);
INSERT INTO `agenda_item_guests` VALUES (6, 1, 4);
INSERT INTO `agenda_item_guests` VALUES (7, 1, 6);
INSERT INTO `agenda_item_guests` VALUES (8, 1, 8);

-- ----------------------------
-- Table structure for agenda_items
-- ----------------------------
DROP TABLE IF EXISTS `agenda_items`;
CREATE TABLE `agenda_items`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日程细项ID',
  `agenda_id` bigint NOT NULL COMMENT '所属议程ID',
  `subject` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '演讲/环节主题',
  `start_time` time NULL DEFAULT NULL COMMENT '环节开始时间',
  `end_time` time NULL DEFAULT NULL COMMENT '环节结束时间',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序权重',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_items_agenda`(`agenda_id` ASC) USING BTREE,
  CONSTRAINT `fk_items_agenda` FOREIGN KEY (`agenda_id`) REFERENCES `conference_agendas` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 14 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '日程细目表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of agenda_items
-- ----------------------------
INSERT INTO `agenda_items` VALUES (1, 1, '领导致辞', '09:00:00', '09:20:00', 1);
INSERT INTO `agenda_items` VALUES (2, 1, '主旨演讲：数字经济与安全共生', '09:20:00', '09:50:00', 2);
INSERT INTO `agenda_items` VALUES (3, 1, '院士圆桌：AI时代的挑战与机遇', '09:50:00', '10:30:00', 3);
INSERT INTO `agenda_items` VALUES (4, 1, '《2025数字安全白皮书》发布仪式', '10:30:00', '10:45:00', 4);
INSERT INTO `agenda_items` VALUES (5, 1, '领导致辞', '09:00:00', '09:20:00', 1);
INSERT INTO `agenda_items` VALUES (6, 1, '主旨演讲：数字经济与安全共生', '09:20:00', '09:50:00', 2);
INSERT INTO `agenda_items` VALUES (7, 1, '院士圆桌：AI时代的挑战与机遇', '09:50:00', '10:30:00', 3);
INSERT INTO `agenda_items` VALUES (8, 1, '《2025数字安全白皮书》发布仪式', '10:30:00', '10:45:00', 4);
INSERT INTO `agenda_items` VALUES (9, 2, '致辞', '14:00:00', '14:10:00', 1);
INSERT INTO `agenda_items` VALUES (10, 2, '主题演讲：安恒信息AI+产品', '14:10:00', '14:25:00', 2);
INSERT INTO `agenda_items` VALUES (11, 2, '主题演讲：安恒信息AI+服务', '14:25:00', '14:40:00', 3);
INSERT INTO `agenda_items` VALUES (12, 2, '安恒信息AI+服务全景图发布仪式', '14:40:00', '14:45:00', 4);
INSERT INTO `agenda_items` VALUES (13, 2, '安恒信息恒脑3.0发布仪式', '14:45:00', '14:50:00', 5);

-- ----------------------------
-- Table structure for comments
-- ----------------------------
DROP TABLE IF EXISTS `comments`;
CREATE TABLE `comments`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '评论主键ID',
  `user_id` bigint NOT NULL COMMENT '评论用户ID',
  `target_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '目标类型(POST, ACTIVITY, LIVE)',
  `target_id` bigint NOT NULL COMMENT '目标对象ID',
  `content` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '评论内容',
  `parent_id` bigint NULL DEFAULT NULL COMMENT '父评论ID(楼中楼)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_comm_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_comm_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 31 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '统一评论表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of comments
-- ----------------------------
INSERT INTO `comments` VALUES (1, 1, 'POST', 1, '11', NULL, NULL);
INSERT INTO `comments` VALUES (2, 1, 'POST', 2, '嘻嘻', NULL, NULL);
INSERT INTO `comments` VALUES (3, 2, 'ACTIVITY', 1, '123木头人，谁先转头谁傻逼', NULL, '2025-12-08 21:48:36');
INSERT INTO `comments` VALUES (4, 2, 'ACTIVITY', 1, '321人头木，谁傻逼谁头先转', 3, '2025-12-08 22:07:54');
INSERT INTO `comments` VALUES (5, 3, 'ACTIVITY', 1, '为什么有这么多课设？', NULL, '2025-12-08 22:18:37');
INSERT INTO `comments` VALUES (6, 4, 'ACTIVITY', 1, '就是就是，想死的心都有了', 5, '2025-12-08 22:19:38');
INSERT INTO `comments` VALUES (7, 3, 'ACTIVITY', 1, 'jxy来了吗？', NULL, '2025-12-08 22:26:52');
INSERT INTO `comments` VALUES (8, 2, 'ACTIVITY', 1, '什么！你们做课设居然不叫我？！', 7, '2025-12-08 22:27:37');
INSERT INTO `comments` VALUES (9, 4, 'ACTIVITY', 1, '哈哈哈哈哈哈，你也没问啊', 7, '2025-12-08 22:28:50');
INSERT INTO `comments` VALUES (10, 4, 'ACTIVITY', 1, '嘻嘻', 8, '2025-12-08 22:33:43');
INSERT INTO `comments` VALUES (11, 4, 'ACTIVITY', 1, '123', 10, '2025-12-08 22:45:56');
INSERT INTO `comments` VALUES (12, 4, 'ACTIVITY', 1, '12345678999043982·6517589432任4568321895也', 9, '2025-12-08 22:46:18');
INSERT INTO `comments` VALUES (13, 4, 'ACTIVITY', 1, '123', 8, '2025-12-08 23:50:51');
INSERT INTO `comments` VALUES (14, 4, 'ACTIVITY', 1, '123456', 8, '2025-12-08 23:52:51');
INSERT INTO `comments` VALUES (15, 4, 'ACTIVITY', 1, '123', 9, '2025-12-08 23:59:54');
INSERT INTO `comments` VALUES (16, 4, 'ACTIVITY', 1, '123', 8, '2025-12-09 00:03:31');
INSERT INTO `comments` VALUES (17, 4, 'ACTIVITY', 1, '嘻嘻', 6, '2025-12-09 01:13:12');
INSERT INTO `comments` VALUES (18, 4, 'ACTIVITY', 1, '123', 8, '2025-12-09 01:27:23');
INSERT INTO `comments` VALUES (19, 2, 'ACTIVITY', 1, '123\n', NULL, '2025-12-09 17:26:50');
INSERT INTO `comments` VALUES (20, 2, 'ACTIVITY', 1, '123', 19, '2025-12-09 17:26:57');
INSERT INTO `comments` VALUES (21, 2, 'LIVE', 1, '1111', NULL, '2025-12-10 02:01:53');
INSERT INTO `comments` VALUES (22, 2, 'LIVE', 64, '111', NULL, '2025-12-10 02:03:36');
INSERT INTO `comments` VALUES (23, 2, 'LIVE', 64, '123', NULL, '2025-12-10 02:29:37');
INSERT INTO `comments` VALUES (24, 3, 'LIVE', 65, '123', NULL, '2025-12-10 16:00:26');
INSERT INTO `comments` VALUES (25, 3, 'LIVE', 67, '123', NULL, '2025-12-10 17:49:32');
INSERT INTO `comments` VALUES (26, 2, 'LIVE', 67, '123456', NULL, '2025-12-10 17:50:34');
INSERT INTO `comments` VALUES (27, 3, 'LIVE', 68, '我是你爹', NULL, '2025-12-10 18:25:33');
INSERT INTO `comments` VALUES (28, 3, 'LIVE', 68, '你说个屁', NULL, '2025-12-10 18:25:54');
INSERT INTO `comments` VALUES (29, 2, 'LIVE', 68, '你是个屁', NULL, '2025-12-10 18:26:06');
INSERT INTO `comments` VALUES (30, 2, 'LIVE', 68, '想想', NULL, '2025-12-10 18:42:05');

-- ----------------------------
-- Table structure for conference_agendas
-- ----------------------------
DROP TABLE IF EXISTS `conference_agendas`;
CREATE TABLE `conference_agendas`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '议程主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `venue_id` bigint NULL DEFAULT NULL COMMENT '关联场馆ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '议程/分论坛标题',
  `tags` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '标签(逗号分隔)',
  `location` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '具体房间/位置',
  `agenda_date` date NULL DEFAULT NULL COMMENT '举办日期',
  `start_time` time NULL DEFAULT NULL COMMENT '开始时间',
  `end_time` time NULL DEFAULT NULL COMMENT '结束时间',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_agendas_conf`(`conference_id` ASC) USING BTREE,
  INDEX `fk_agendas_venue`(`venue_id` ASC) USING BTREE,
  CONSTRAINT `fk_agendas_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_agendas_venue` FOREIGN KEY (`venue_id`) REFERENCES `venues` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '大会议程表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of conference_agendas
-- ----------------------------
INSERT INTO `conference_agendas` VALUES (1, 1, 1, '2025中国数谷·西湖论剑大会主论坛', '主论坛,AI,开幕式', '中国数谷大厦2号楼', '2025-05-10', '09:00:00', '12:00:00', '2025-11-26 10:32:02');
INSERT INTO `conference_agendas` VALUES (2, 1, 2, '西湖论剑AI+新品发布会', '新品发布,黑科技', '安恒大厦2层', '2025-05-10', '14:00:00', '16:40:00', '2025-11-26 10:32:02');
INSERT INTO `conference_agendas` VALUES (3, 1, 1, 'AI智能体应用与安全治理论坛', 'AI治理,安全', '中国数谷大厦3层', '2025-05-10', '13:30:00', '17:00:00', '2025-11-26 10:32:02');
INSERT INTO `conference_agendas` VALUES (4, 1, 1, '数据安全流通论坛', '数据要素,流通', '中国数谷大厦3层', '2025-05-10', '13:30:00', '17:00:00', '2025-11-26 10:32:02');
INSERT INTO `conference_agendas` VALUES (5, 1, 2, '金融行业AI与数据安全研讨会', '金融,行业应用', '安恒大厦3层', '2025-05-11', '09:00:00', '12:00:00', '2025-11-26 10:32:02');
INSERT INTO `conference_agendas` VALUES (6, 1, 2, '低空安全专题研讨会', '低空经济,新赛道', '安恒大厦3层', '2025-05-11', '14:00:00', '17:00:00', '2025-11-26 10:32:02');

-- ----------------------------
-- Table structure for exhibitors
-- ----------------------------
DROP TABLE IF EXISTS `exhibitors`;
CREATE TABLE `exhibitors`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '展商主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '展商名称',
  `logo_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'Logo URL',
  `video_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '宣传视频URL',
  `intro_article` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '详细介绍(富文本)',
  `booth_location` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '展位号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_exhib_conf`(`conference_id` ASC) USING BTREE,
  CONSTRAINT `fk_exhib_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '展商表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of exhibitors
-- ----------------------------
INSERT INTO `exhibitors` VALUES (1, 1, '安恒信息', 'http://localhost:9000/xihu-conference/exhibitors/images/logo/dbappsecurity.jpg', 'http://localhost:9000/xihu-conference/exhibitors/videos/dbappsecurity.mp4', '<p>中国数谷致力于打造数字经济高地...</p>\n<p><strong>我们的核心产品：</strong></p>\n<img src=\"https://oss.com/images/product-a.jpg\" style=\"width:100%;\" />\n<p>如上图所示，该产品具备以下特性...</p>', 'A01');
INSERT INTO `exhibitors` VALUES (2, 1, '中国数谷', 'http://localhost:9000/xihu-conference/exhibitors/images/logo/china-digital-valley.jpg', 'http://localhost:9000/xihu-conference/exhibitors/videos/china-digital-valley.mp4', '<p>中国数谷致力于打造安全可信的云网基础设施...</p>', 'A02');

-- ----------------------------
-- Table structure for guests
-- ----------------------------
DROP TABLE IF EXISTS `guests`;
CREATE TABLE `guests`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '嘉宾主键ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '姓名',
  `avatar_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像URL',
  `intro` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '简介',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '嘉宾库' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of guests
-- ----------------------------
INSERT INTO `guests` VALUES (1, '邬贺铨', 'http://localhost:9000/xihu-conference/guests/wu-jiangxing.png', '中国工程院院士，光纤传送网与宽带信息网专家。');
INSERT INTO `guests` VALUES (2, '邬江兴', 'http://localhost:9000/xihu-conference/guests/li-min.jpg', '中国工程院院士，通信与信息系统专家。');
INSERT INTO `guests` VALUES (3, '杨小牛', 'http://localhost:9000/xihu-conference/guests/liu-shijin.png', '中国工程院院士，信号处理技术专家。');
INSERT INTO `guests` VALUES (4, '冯登国', 'http://localhost:9000/xihu-conference/guests/song-jierong.jpg', '中国科学院院士，网络与信息安全专家。');
INSERT INTO `guests` VALUES (5, '夏学平', 'http://localhost:9000/xihu-conference/guests/wang-gang.png', '中国网络空间研究院原党委书记、院长，西湖论剑大会专委会主任委员。');
INSERT INTO `guests` VALUES (6, '王纲', 'http://localhost:9000/xihu-conference/guests/wang-lianyin.png', '中央宣传部副部长。');
INSERT INTO `guests` VALUES (7, '刘世锦', 'http://localhost:9000/xihu-conference/guests/wei-liang.jpg', '第十三届全国政协经济委员会副主任，国务院发展研究中心原副主任。');
INSERT INTO `guests` VALUES (8, '王连印', 'http://localhost:9000/xihu-conference/guests/wu-shizhong.jpg', '中国网络安全审查技术与认证中心原党委书记。');
INSERT INTO `guests` VALUES (9, '吴世忠', 'http://localhost:9000/xihu-conference/guests/xia-xueping.jpg', '中国工程院院士。');
INSERT INTO `guests` VALUES (10, '宋皆荣', 'http://localhost:9000/xihu-conference/guests/zhang-xianghong.jpeg', '浙江省网络空间安全协会理事长。');

-- ----------------------------
-- Table structure for highlight_gallery
-- ----------------------------
DROP TABLE IF EXISTS `highlight_gallery`;
CREATE TABLE `highlight_gallery`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '媒体主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `agenda_id` bigint NULL DEFAULT NULL COMMENT '关联议程ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '标题',
  `media_type` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '类型(IMAGE, VIDEO)',
  `media_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '资源URL',
  `thumbnail_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '缩略图URL',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '描述',
  `is_recommend` tinyint(1) NULL DEFAULT 0 COMMENT '推荐(0=否, 1=是)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_gallery_conf`(`conference_id` ASC) USING BTREE,
  INDEX `fk_gallery_agenda`(`agenda_id` ASC) USING BTREE,
  CONSTRAINT `fk_gallery_agenda` FOREIGN KEY (`agenda_id`) REFERENCES `conference_agendas` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_gallery_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '精彩图片视频库' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of highlight_gallery
-- ----------------------------
INSERT INTO `highlight_gallery` VALUES (1, 1, 1, '主论坛现场盛况', 'IMAGE', 'http://localhost:9000/xihu-conference/news/images/news-image-1.jpg', 'http://localhost:9000/xihu-conference/news/images/news-image-1.jpg', NULL, 1, '2025-11-26 10:33:26');
INSERT INTO `highlight_gallery` VALUES (2, 1, 2, '新品发布启动仪式', 'IMAGE', 'http://localhost:9000/xihu-conference/news/images/news-image-2.jpg', 'http://localhost:9000/xihu-conference/news/images/news-image-2.jpg', NULL, 1, '2025-11-26 10:33:26');
INSERT INTO `highlight_gallery` VALUES (3, 1, 1, '院士精彩发言片段', 'VIDEO', 'http://localhost:9000/xihu-conference/news/videos/news-video-3.mp4', 'http://localhost:9000/xihu-conference/news/videos/news-video-3.mp4', NULL, 1, '2025-11-26 10:33:26');

-- ----------------------------
-- Table structure for interaction_logs
-- ----------------------------
DROP TABLE IF EXISTS `interaction_logs`;
CREATE TABLE `interaction_logs`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `target_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '目标类型(NEWS, POST, ACTIVITY, MATERIAL)',
  `target_id` bigint NOT NULL COMMENT '目标对象ID',
  `action_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '动作(LIKE, SHARE, DOWNLOAD, VIEW)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_action`(`user_id` ASC, `target_type` ASC, `target_id` ASC, `action_type` ASC) USING BTREE,
  CONSTRAINT `fk_interact_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 226 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '互动记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of interaction_logs
-- ----------------------------
INSERT INTO `interaction_logs` VALUES (1, 1, 'LIVE', 1, 'LIKE', '2025-11-26 10:33:26');
INSERT INTO `interaction_logs` VALUES (9, 1, 'ACTIVITY', 2, 'LIKE', '2025-12-08 15:55:02');
INSERT INTO `interaction_logs` VALUES (10, 1, 'ACTIVITY', 3, 'LIKE', '2025-12-08 16:31:21');
INSERT INTO `interaction_logs` VALUES (11, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 19:59:34');
INSERT INTO `interaction_logs` VALUES (12, 2, 'ACTIVITY', 1, 'LIKE', '2025-12-08 20:00:05');
INSERT INTO `interaction_logs` VALUES (14, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:00:47');
INSERT INTO `interaction_logs` VALUES (17, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:00:57');
INSERT INTO `interaction_logs` VALUES (18, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:01:14');
INSERT INTO `interaction_logs` VALUES (22, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:04:26');
INSERT INTO `interaction_logs` VALUES (24, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:04:31');
INSERT INTO `interaction_logs` VALUES (25, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:06:43');
INSERT INTO `interaction_logs` VALUES (26, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:07:18');
INSERT INTO `interaction_logs` VALUES (27, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:07:57');
INSERT INTO `interaction_logs` VALUES (28, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:08:33');
INSERT INTO `interaction_logs` VALUES (30, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:08:40');
INSERT INTO `interaction_logs` VALUES (31, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:09:31');
INSERT INTO `interaction_logs` VALUES (33, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:09:42');
INSERT INTO `interaction_logs` VALUES (34, 2, 'ACTIVITY', 2, 'LIKE', '2025-12-08 20:09:45');
INSERT INTO `interaction_logs` VALUES (36, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:09:48');
INSERT INTO `interaction_logs` VALUES (38, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:11:20');
INSERT INTO `interaction_logs` VALUES (39, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:12:47');
INSERT INTO `interaction_logs` VALUES (40, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:12:59');
INSERT INTO `interaction_logs` VALUES (41, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:27:30');
INSERT INTO `interaction_logs` VALUES (42, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:29:41');
INSERT INTO `interaction_logs` VALUES (44, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:31:11');
INSERT INTO `interaction_logs` VALUES (45, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:31:17');
INSERT INTO `interaction_logs` VALUES (47, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:31:46');
INSERT INTO `interaction_logs` VALUES (48, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:31:50');
INSERT INTO `interaction_logs` VALUES (49, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:32:06');
INSERT INTO `interaction_logs` VALUES (50, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:33:29');
INSERT INTO `interaction_logs` VALUES (51, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-08 20:33:34');
INSERT INTO `interaction_logs` VALUES (52, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:35:15');
INSERT INTO `interaction_logs` VALUES (53, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 20:57:32');
INSERT INTO `interaction_logs` VALUES (54, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 21:35:27');
INSERT INTO `interaction_logs` VALUES (55, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 21:41:13');
INSERT INTO `interaction_logs` VALUES (56, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 21:48:09');
INSERT INTO `interaction_logs` VALUES (57, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 21:49:52');
INSERT INTO `interaction_logs` VALUES (58, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:04:22');
INSERT INTO `interaction_logs` VALUES (59, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:07:18');
INSERT INTO `interaction_logs` VALUES (60, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:14:40');
INSERT INTO `interaction_logs` VALUES (61, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:16:47');
INSERT INTO `interaction_logs` VALUES (62, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:17:56');
INSERT INTO `interaction_logs` VALUES (63, 3, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:18:16');
INSERT INTO `interaction_logs` VALUES (64, 3, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:18:52');
INSERT INTO `interaction_logs` VALUES (65, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:19:16');
INSERT INTO `interaction_logs` VALUES (66, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:20:00');
INSERT INTO `interaction_logs` VALUES (67, 3, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:25:29');
INSERT INTO `interaction_logs` VALUES (68, 3, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:25:53');
INSERT INTO `interaction_logs` VALUES (69, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:27:14');
INSERT INTO `interaction_logs` VALUES (70, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:28:24');
INSERT INTO `interaction_logs` VALUES (71, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:33:11');
INSERT INTO `interaction_logs` VALUES (72, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:33:48');
INSERT INTO `interaction_logs` VALUES (73, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:44:43');
INSERT INTO `interaction_logs` VALUES (74, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 22:45:47');
INSERT INTO `interaction_logs` VALUES (75, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 23:31:59');
INSERT INTO `interaction_logs` VALUES (76, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 23:32:10');
INSERT INTO `interaction_logs` VALUES (77, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 23:50:40');
INSERT INTO `interaction_logs` VALUES (78, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 23:51:24');
INSERT INTO `interaction_logs` VALUES (79, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 23:53:02');
INSERT INTO `interaction_logs` VALUES (80, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-08 23:59:28');
INSERT INTO `interaction_logs` VALUES (81, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 00:00:36');
INSERT INTO `interaction_logs` VALUES (82, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 00:03:18');
INSERT INTO `interaction_logs` VALUES (83, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 00:03:37');
INSERT INTO `interaction_logs` VALUES (84, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 00:10:58');
INSERT INTO `interaction_logs` VALUES (85, 4, 'ACTIVITY', 2, 'VIEW', '2025-12-09 00:11:05');
INSERT INTO `interaction_logs` VALUES (86, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 00:11:08');
INSERT INTO `interaction_logs` VALUES (87, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 00:17:06');
INSERT INTO `interaction_logs` VALUES (88, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:06:01');
INSERT INTO `interaction_logs` VALUES (89, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:06:21');
INSERT INTO `interaction_logs` VALUES (90, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:09:17');
INSERT INTO `interaction_logs` VALUES (91, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:09:41');
INSERT INTO `interaction_logs` VALUES (92, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:09:50');
INSERT INTO `interaction_logs` VALUES (93, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:10:40');
INSERT INTO `interaction_logs` VALUES (94, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:12:17');
INSERT INTO `interaction_logs` VALUES (95, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:12:35');
INSERT INTO `interaction_logs` VALUES (96, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:12:35');
INSERT INTO `interaction_logs` VALUES (97, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:12:47');
INSERT INTO `interaction_logs` VALUES (98, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:12:47');
INSERT INTO `interaction_logs` VALUES (99, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:13:01');
INSERT INTO `interaction_logs` VALUES (100, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:18:18');
INSERT INTO `interaction_logs` VALUES (101, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:18:39');
INSERT INTO `interaction_logs` VALUES (102, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:22:33');
INSERT INTO `interaction_logs` VALUES (103, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:22:37');
INSERT INTO `interaction_logs` VALUES (104, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:22:45');
INSERT INTO `interaction_logs` VALUES (105, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:23:03');
INSERT INTO `interaction_logs` VALUES (106, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:27:14');
INSERT INTO `interaction_logs` VALUES (107, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:27:15');
INSERT INTO `interaction_logs` VALUES (108, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:31:11');
INSERT INTO `interaction_logs` VALUES (109, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:31:15');
INSERT INTO `interaction_logs` VALUES (110, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:31:22');
INSERT INTO `interaction_logs` VALUES (111, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:37:00');
INSERT INTO `interaction_logs` VALUES (112, 4, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:37:08');
INSERT INTO `interaction_logs` VALUES (113, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:37:48');
INSERT INTO `interaction_logs` VALUES (114, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:37:53');
INSERT INTO `interaction_logs` VALUES (115, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:40:32');
INSERT INTO `interaction_logs` VALUES (116, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:41:53');
INSERT INTO `interaction_logs` VALUES (117, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:46:13');
INSERT INTO `interaction_logs` VALUES (118, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 01:53:24');
INSERT INTO `interaction_logs` VALUES (119, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 02:01:21');
INSERT INTO `interaction_logs` VALUES (120, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 02:04:26');
INSERT INTO `interaction_logs` VALUES (121, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:06:34');
INSERT INTO `interaction_logs` VALUES (122, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 17:07:04');
INSERT INTO `interaction_logs` VALUES (123, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:07:07');
INSERT INTO `interaction_logs` VALUES (124, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 17:08:03');
INSERT INTO `interaction_logs` VALUES (125, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 17:08:58');
INSERT INTO `interaction_logs` VALUES (126, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 17:09:31');
INSERT INTO `interaction_logs` VALUES (127, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:09:56');
INSERT INTO `interaction_logs` VALUES (128, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:14:59');
INSERT INTO `interaction_logs` VALUES (129, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:26:27');
INSERT INTO `interaction_logs` VALUES (130, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:26:33');
INSERT INTO `interaction_logs` VALUES (131, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:31:24');
INSERT INTO `interaction_logs` VALUES (132, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:33:28');
INSERT INTO `interaction_logs` VALUES (133, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 17:33:33');
INSERT INTO `interaction_logs` VALUES (134, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:35:13');
INSERT INTO `interaction_logs` VALUES (135, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 20:35:25');
INSERT INTO `interaction_logs` VALUES (136, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 20:43:33');
INSERT INTO `interaction_logs` VALUES (137, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 20:43:45');
INSERT INTO `interaction_logs` VALUES (138, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:43:49');
INSERT INTO `interaction_logs` VALUES (139, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:48:33');
INSERT INTO `interaction_logs` VALUES (140, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:48:37');
INSERT INTO `interaction_logs` VALUES (141, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:48:39');
INSERT INTO `interaction_logs` VALUES (142, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 20:48:43');
INSERT INTO `interaction_logs` VALUES (143, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 20:48:47');
INSERT INTO `interaction_logs` VALUES (144, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:48:49');
INSERT INTO `interaction_logs` VALUES (145, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:49:49');
INSERT INTO `interaction_logs` VALUES (146, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:49:52');
INSERT INTO `interaction_logs` VALUES (147, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:50:40');
INSERT INTO `interaction_logs` VALUES (148, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 20:52:32');
INSERT INTO `interaction_logs` VALUES (149, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 20:57:39');
INSERT INTO `interaction_logs` VALUES (150, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:01:28');
INSERT INTO `interaction_logs` VALUES (151, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 21:02:30');
INSERT INTO `interaction_logs` VALUES (152, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 21:05:14');
INSERT INTO `interaction_logs` VALUES (153, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:05:18');
INSERT INTO `interaction_logs` VALUES (154, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 21:15:00');
INSERT INTO `interaction_logs` VALUES (155, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:15:03');
INSERT INTO `interaction_logs` VALUES (156, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:15:25');
INSERT INTO `interaction_logs` VALUES (157, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:15:35');
INSERT INTO `interaction_logs` VALUES (158, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 21:30:08');
INSERT INTO `interaction_logs` VALUES (159, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:30:11');
INSERT INTO `interaction_logs` VALUES (160, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:31:00');
INSERT INTO `interaction_logs` VALUES (161, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:33:37');
INSERT INTO `interaction_logs` VALUES (162, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:43:49');
INSERT INTO `interaction_logs` VALUES (163, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:54:53');
INSERT INTO `interaction_logs` VALUES (164, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:55:28');
INSERT INTO `interaction_logs` VALUES (165, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:55:51');
INSERT INTO `interaction_logs` VALUES (166, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 21:56:11');
INSERT INTO `interaction_logs` VALUES (167, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 22:00:35');
INSERT INTO `interaction_logs` VALUES (168, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 22:20:11');
INSERT INTO `interaction_logs` VALUES (169, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 22:22:28');
INSERT INTO `interaction_logs` VALUES (170, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 22:22:31');
INSERT INTO `interaction_logs` VALUES (171, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 22:22:59');
INSERT INTO `interaction_logs` VALUES (172, 2, 'ACTIVITY', 2, 'SHARE', '2025-12-09 22:23:09');
INSERT INTO `interaction_logs` VALUES (173, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 22:59:56');
INSERT INTO `interaction_logs` VALUES (174, 2, 'ACTIVITY', 1, 'FAVORITE', '2025-12-09 23:00:00');
INSERT INTO `interaction_logs` VALUES (175, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:00:03');
INSERT INTO `interaction_logs` VALUES (176, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 23:00:06');
INSERT INTO `interaction_logs` VALUES (177, 2, 'ACTIVITY', 2, 'FAVORITE', '2025-12-09 23:00:09');
INSERT INTO `interaction_logs` VALUES (178, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:00:11');
INSERT INTO `interaction_logs` VALUES (179, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:00:13');
INSERT INTO `interaction_logs` VALUES (180, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 23:00:15');
INSERT INTO `interaction_logs` VALUES (181, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 23:00:30');
INSERT INTO `interaction_logs` VALUES (182, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 23:07:32');
INSERT INTO `interaction_logs` VALUES (183, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 23:07:40');
INSERT INTO `interaction_logs` VALUES (184, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:09:25');
INSERT INTO `interaction_logs` VALUES (185, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:09:37');
INSERT INTO `interaction_logs` VALUES (186, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:09:51');
INSERT INTO `interaction_logs` VALUES (187, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:09:54');
INSERT INTO `interaction_logs` VALUES (188, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:14:17');
INSERT INTO `interaction_logs` VALUES (189, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:15:36');
INSERT INTO `interaction_logs` VALUES (190, 2, 'LIVE', 62, 'SHARE', '2025-12-09 23:22:54');
INSERT INTO `interaction_logs` VALUES (191, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:26:46');
INSERT INTO `interaction_logs` VALUES (192, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:26:53');
INSERT INTO `interaction_logs` VALUES (193, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:47:25');
INSERT INTO `interaction_logs` VALUES (194, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 23:47:36');
INSERT INTO `interaction_logs` VALUES (195, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:47:39');
INSERT INTO `interaction_logs` VALUES (196, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-09 23:47:59');
INSERT INTO `interaction_logs` VALUES (197, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:48:02');
INSERT INTO `interaction_logs` VALUES (198, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:48:54');
INSERT INTO `interaction_logs` VALUES (199, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:48:59');
INSERT INTO `interaction_logs` VALUES (200, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:49:15');
INSERT INTO `interaction_logs` VALUES (201, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:49:25');
INSERT INTO `interaction_logs` VALUES (202, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:49:42');
INSERT INTO `interaction_logs` VALUES (203, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:50:26');
INSERT INTO `interaction_logs` VALUES (204, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-09 23:50:35');
INSERT INTO `interaction_logs` VALUES (205, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:15:08');
INSERT INTO `interaction_logs` VALUES (206, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:21:59');
INSERT INTO `interaction_logs` VALUES (207, 2, 'ACTIVITY', 2, 'VIEW', '2025-12-10 00:22:03');
INSERT INTO `interaction_logs` VALUES (208, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:22:16');
INSERT INTO `interaction_logs` VALUES (209, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:22:50');
INSERT INTO `interaction_logs` VALUES (210, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:22:55');
INSERT INTO `interaction_logs` VALUES (211, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:23:03');
INSERT INTO `interaction_logs` VALUES (212, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:23:20');
INSERT INTO `interaction_logs` VALUES (213, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:23:34');
INSERT INTO `interaction_logs` VALUES (214, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:24:15');
INSERT INTO `interaction_logs` VALUES (215, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 00:43:00');
INSERT INTO `interaction_logs` VALUES (216, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 01:00:52');
INSERT INTO `interaction_logs` VALUES (217, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 01:13:14');
INSERT INTO `interaction_logs` VALUES (218, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 01:14:44');
INSERT INTO `interaction_logs` VALUES (219, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 01:15:12');
INSERT INTO `interaction_logs` VALUES (220, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 01:16:14');
INSERT INTO `interaction_logs` VALUES (221, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 01:25:02');
INSERT INTO `interaction_logs` VALUES (222, 2, 'LIVE', 67, 'SHARE', '2025-12-10 17:05:09');
INSERT INTO `interaction_logs` VALUES (223, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 19:43:23');
INSERT INTO `interaction_logs` VALUES (224, 2, 'ACTIVITY', 1, 'SHARE', '2025-12-10 19:43:27');
INSERT INTO `interaction_logs` VALUES (225, 2, 'ACTIVITY', 1, 'VIEW', '2025-12-10 19:43:45');

-- ----------------------------
-- Table structure for live_questions
-- ----------------------------
DROP TABLE IF EXISTS `live_questions`;
CREATE TABLE `live_questions`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `live_id` bigint NOT NULL COMMENT '直播ID (关联 live_replays)',
  `user_id` bigint NOT NULL COMMENT '提问用户ID',
  `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '提问内容',
  `status` int NULL DEFAULT 0 COMMENT '状态：0-未回答，1-已回答',
  `answer_content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '回答内容',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_lq_live`(`live_id` ASC) USING BTREE,
  INDEX `fk_lq_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_lq_live` FOREIGN KEY (`live_id`) REFERENCES `live_replays` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_lq_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '直播提问表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of live_questions
-- ----------------------------
INSERT INTO `live_questions` VALUES (1, 64, 2, '我想知道为什么一天有24小时？', 1, '嘻嘻嘻，我也想知道', '2025-12-10 02:16:39');

-- ----------------------------
-- Table structure for live_replays
-- ----------------------------
DROP TABLE IF EXISTS `live_replays`;
CREATE TABLE `live_replays`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '直播主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `agenda_id` bigint NULL DEFAULT NULL COMMENT '关联议程ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '直播标题',
  `cover_img` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图URL',
  `video_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '直播流/回放地址',
  `push_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '推流地址(主播用)',
  `status` int NULL DEFAULT 0 COMMENT '状态(0=预告, 1=直播中, 2=回放)',
  `view_count` int NULL DEFAULT 0 COMMENT '观看数',
  `like_count` int NULL DEFAULT 0 COMMENT '点赞数',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `start_time` datetime NULL DEFAULT NULL COMMENT '直播开始时间',
  `end_time` datetime NULL DEFAULT NULL COMMENT '直播结束时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_live_conf`(`conference_id` ASC) USING BTREE,
  INDEX `fk_live_agenda`(`agenda_id` ASC) USING BTREE,
  CONSTRAINT `fk_live_agenda` FOREIGN KEY (`agenda_id`) REFERENCES `conference_agendas` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_live_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 70 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '直播回放表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of live_replays
-- ----------------------------
INSERT INTO `live_replays` VALUES (1, 1, 1, '2025中国数谷·西湖论剑大会主论坛-回放', 'http://localhost:9000/xihu-conference/replays/images/2025_cover.png', 'http://localhost:9000/xihu-conference/replays/videos/2025-china-digital-valley-xihu-lunjiang-main-forum/raw.m3u8', NULL, 2, 25788, 0, '2025-11-26 10:33:26', NULL, NULL);
INSERT INTO `live_replays` VALUES (2, 1, 2, '西湖论剑AI+新品发布会-回放', 'http://localhost:9000/xihu-conference/replays/images/xihu_cover.png', 'http://localhost:9000/xihu-conference/replays/videos/xihu-lunjiang-ai-plus-new-product-launch/raw.m3u8', NULL, 2, 8904, 0, '2025-11-26 10:33:26', NULL, NULL);
INSERT INTO `live_replays` VALUES (3, 1, 3, 'AI智能体应用与安全治理论坛-回放', 'http://localhost:9000/xihu-conference/replays/images/ai_cover.png', 'http://localhost:9000/xihu-conference/replays/videos/ai-agent-application-and-security-governance-forum/raw.m3u8', NULL, 2, 8, 0, '2025-11-27 01:58:10', NULL, NULL);
INSERT INTO `live_replays` VALUES (64, 1, 6, '低空安全专题研讨会', 'http://localhost:9000/xihu-conference/replays/images/conference-2022.png', 'http://localhost:9000/xihu-conference/replays/videos/live_64/stream_64.m3u8', 'rtmp://localhost:1935/live/stream_64?key=8f537bedb19d44fcb0fdeea72a9dfc0b_64', 2, 1500, 12, '2025-12-10 02:03:00', '2025-12-10 02:03:14', '2025-12-10 02:53:39');
INSERT INTO `live_replays` VALUES (69, 1, 5, '金融行业AI与数据安全研讨会', 'http://localhost:9000/xihu-conference/replays/images/conference-2023.png', 'http://localhost:8080/live/stream_69.m3u8', 'rtmp://localhost:1935/live/stream_69?key=538f3a3e18da4fbeaa9de67d5507f5d4_69', 1, 0, 0, '2025-12-10 19:38:55', '2025-12-10 19:39:38', NULL);

-- ----------------------------
-- Table structure for live_signatures
-- ----------------------------
DROP TABLE IF EXISTS `live_signatures`;
CREATE TABLE `live_signatures`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `live_id` bigint NOT NULL COMMENT '直播ID (关联 live_replays)',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `content` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '签名/留言内容',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_ls_live`(`live_id` ASC) USING BTREE,
  INDEX `fk_ls_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_ls_live` FOREIGN KEY (`live_id`) REFERENCES `live_replays` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_ls_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 19 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '直播签名墙表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of live_signatures
-- ----------------------------
INSERT INTO `live_signatures` VALUES (1, 64, 2, '嘻嘻嘻', '2025-12-10 02:16:50');
INSERT INTO `live_signatures` VALUES (2, 64, 2, '1234', '2025-12-10 02:32:03');
INSERT INTO `live_signatures` VALUES (3, 64, 2, '12345', '2025-12-10 02:32:06');
INSERT INTO `live_signatures` VALUES (4, 64, 2, '123456', '2025-12-10 02:32:10');

-- ----------------------------
-- Table structure for lottery_records
-- ----------------------------
DROP TABLE IF EXISTS `lottery_records`;
CREATE TABLE `lottery_records`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `prize_id` bigint NULL DEFAULT NULL COMMENT '中奖奖品ID(未中为NULL)',
  `is_win` tinyint(1) NULL DEFAULT 0 COMMENT '是否中奖',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '抽奖时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_lottery_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_lottery_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '抽奖记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of lottery_records
-- ----------------------------
INSERT INTO `lottery_records` VALUES (1, 2, 3, 1, '2025-12-08 17:18:58');
INSERT INTO `lottery_records` VALUES (2, 2, 2, 1, '2025-12-08 17:19:11');
INSERT INTO `lottery_records` VALUES (3, 2, 3, 1, '2025-12-08 17:19:18');

-- ----------------------------
-- Table structure for materials
-- ----------------------------
DROP TABLE IF EXISTS `materials`;
CREATE TABLE `materials`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '资料主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '资料标题',
  `cover_img` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '封面图URL',
  `file_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '下载地址URL',
  `file_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'PDF' COMMENT '文件类型(PDF, PPT)',
  `download_count` int NULL DEFAULT 0 COMMENT '下载次数',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_mat_conf`(`conference_id` ASC) USING BTREE,
  CONSTRAINT `fk_mat_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '资料文件表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of materials
-- ----------------------------
INSERT INTO `materials` VALUES (1, 1, 'AI驱动安全运营技术白皮书', 'http://localhost:9000/xihu-conference/materials/images/ppt-cover-1.png', 'http://localhost:9000/xihu-conference/materials/pdf/ppt-1.pdf', 'PPT', 9, '2025-11-27 01:57:00');
INSERT INTO `materials` VALUES (2, 1, '大会资料-3', 'http://localhost:9000/xihu-conference/materials/images/ppt-cover-2.png', 'http://localhost:9000/xihu-conference/materials/pdf/ppt-2.pdf', 'PPT', 4, '2025-11-27 01:57:00');
INSERT INTO `materials` VALUES (3, 1, '大会资料-4', 'http://localhost:9000/xihu-conference/materials/images/ppt-cover-3.png', 'http://localhost:9000/xihu-conference/materials/pdf/ppt-3.pdf', 'PPT', 0, '2025-11-27 01:57:00');
INSERT INTO `materials` VALUES (4, 1, '大会资料-5', 'http://localhost:9000/xihu-conference/materials/images/book_qiye.jpg', 'http://localhost:9000/xihu-conference/materials/pdf/book_qiye.pdf', 'BOOK', 0, '2025-11-27 01:57:00');
INSERT INTO `materials` VALUES (5, 1, '大会资料-6', 'http://localhost:9000/xihu-conference/materials/images/book_dibajie.jpg', 'http://localhost:9000/xihu-conference/materials/pdf/book-dibajie.pdf', 'BOOK', 0, '2025-11-27 01:57:00');
INSERT INTO `materials` VALUES (6, 1, '大会资料-7', 'http://localhost:9000/xihu-conference/materials/images/book_tiyu.png', 'http://localhost:9000/xihu-conference/materials/pdf/book-tiyu.pdf', 'BOOK', 0, '2025-11-27 01:57:00');

-- ----------------------------
-- Table structure for news_articles
-- ----------------------------
DROP TABLE IF EXISTS `news_articles`;
CREATE TABLE `news_articles`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '新闻主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '新闻标题',
  `cover_img` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '列表封面图URL',
  `publisher` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '大会组委会' COMMENT '发布方/来源',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '新闻正文(富文本)',
  `publish_date` date NULL DEFAULT NULL COMMENT '发布日期',
  `view_count` int NULL DEFAULT 0 COMMENT '浏览量',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_news_conf`(`conference_id` ASC) USING BTREE,
  CONSTRAINT `fk_news_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '新闻资讯表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of news_articles
-- ----------------------------
INSERT INTO `news_articles` VALUES (1, 1, '西湖论剑 | “AI论剑”会议智能体助手正式上线！打造你的定制智能体只需一步', 'http://localhost:9000/xihu-conference/news/articles/cover_a1.png', '大会组委会', '<p>西湖论剑智能体助手重磅上线，由安恒信息恒脑大模型提供技术支持...</p>', '2025-05-08', 25788, '2025-11-26 10:33:26');
INSERT INTO `news_articles` VALUES (2, 1, '西湖论剑 | 5.10 智能体论剑风暴来袭！「解码智能体DNA」应用创新实践与安全治理', 'http://localhost:9000/xihu-conference/news/articles/cover_a2.png', '大会组委会', '<p>本次论坛将深入探讨智能体在各行各业的应用...</p>', '2025-05-06', 12304, '2025-11-26 10:33:26');
INSERT INTO `news_articles` VALUES (3, 1, '数智无界，安全共生 | 2025中国数谷·西湖论剑大会定档', 'http://localhost:9000/xihu-conference/news/articles/cover_a3.png', '新华网', '<p>2025中国数谷·西湖论剑大会将于5月10日在杭州举行...</p>', '2025-04-20', 34002, '2025-11-26 10:33:26');
INSERT INTO `news_articles` VALUES (4, 1, 'AI双轮驱动：西湖论剑安全特训营报名启动！', 'http://localhost:9000/xihu-conference/news/articles/cover_a4.png', '大会组委会', '<p>实战化安全特训营，名额有限，速来报名...</p>', '2025-04-25', 8900, '2025-11-26 10:33:26');
INSERT INTO `news_articles` VALUES (5, 1, '2025中国数谷·西湖论剑大会举行 多项成果发布', 'http://localhost:9000/xihu-conference/news/articles/cover_a5.png', '浙江日报', '<p>大会发布了包括《数据要素安全治理白皮书》在内的多项重要成果...</p>', '2025-05-10', 5600, '2025-11-26 10:33:26');

-- ----------------------------
-- Table structure for orders
-- ----------------------------
DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '订单主键ID',
  `order_no` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '唯一订单号',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `user_id` bigint NOT NULL COMMENT '下单用户ID',
  `activity_id` bigint NOT NULL COMMENT '购买活动ID',
  `amount` decimal(10, 2) NOT NULL COMMENT '金额',
  `status` int NULL DEFAULT 0 COMMENT '状态(0=待付, 1=已付, 2=取消)',
  `payment_time` datetime NULL DEFAULT NULL COMMENT '支付时间',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  `refund_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '退款原因',
  `reject_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '拒绝退款原因',
  `refund_time` datetime NULL DEFAULT NULL COMMENT '退款时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_order_no`(`order_no` ASC) USING BTREE,
  INDEX `fk_orders_act`(`activity_id` ASC) USING BTREE,
  INDEX `fk_orders_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_orders_act` FOREIGN KEY (`activity_id`) REFERENCES `activities` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_orders_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 24 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '订单表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of orders
-- ----------------------------
INSERT INTO `orders` VALUES (1, 'ORDER202511280037510001', 1, 1, 1, 1999.00, 0, NULL, NULL, NULL, NULL, NULL);
INSERT INTO `orders` VALUES (2, 'ORDER202511280053350001', 1, 1, 1, 1999.00, 0, NULL, NULL, NULL, NULL, NULL);
INSERT INTO `orders` VALUES (22, 'ORDER202512100116147090002', 1, 2, 1, 188.00, 4, '2025-12-10 01:17:04', '2025-12-10 01:16:15', '老子明天不上班 (自动退款失败: 支付宝退款失败: Code: 20000, Msg: Service Currently Unavailable, SubCode: aop.ACQ.SYSTEM_ERROR, SubMsg: 系统异...)', NULL, '2025-12-10 01:21:44');
INSERT INTO `orders` VALUES (23, 'ORDER202512100125028790002', 1, 2, 1, 188.00, 4, '2025-12-10 01:25:44', '2025-12-10 01:25:03', '123', NULL, '2025-12-10 01:26:03');

-- ----------------------------
-- Table structure for point_logs
-- ----------------------------
DROP TABLE IF EXISTS `point_logs`;
CREATE TABLE `point_logs`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '流水主键ID',
  `user_id` bigint NOT NULL COMMENT '所属用户ID',
  `change_type` int NOT NULL COMMENT '类型(1=签到, 2=抽奖, 3=分享)',
  `amount` int NOT NULL COMMENT '变动积分',
  `description` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '描述',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_point_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_point_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '积分流水表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of point_logs
-- ----------------------------
INSERT INTO `point_logs` VALUES (1, 1, 1, 100, '每日签到奖励', '2025-11-26 10:33:26');
INSERT INTO `point_logs` VALUES (2, 2, 1, 10, '每日签到', '2025-12-08 17:16:01');
INSERT INTO `point_logs` VALUES (3, 2, 2, -100, '参与抽奖', '2025-12-08 17:18:58');
INSERT INTO `point_logs` VALUES (4, 2, 2, -100, '参与抽奖', '2025-12-08 17:19:11');
INSERT INTO `point_logs` VALUES (5, 2, 2, -100, '参与抽奖', '2025-12-08 17:19:18');
INSERT INTO `point_logs` VALUES (6, 2, 3, 1990, '活动支付奖励', '2025-12-09 02:05:06');
INSERT INTO `point_logs` VALUES (7, 2, 3, 1990, '活动支付奖励', '2025-12-09 21:04:50');
INSERT INTO `point_logs` VALUES (8, 2, 3, 1990, '活动支付奖励', '2025-12-10 00:15:54');
INSERT INTO `point_logs` VALUES (9, 2, 3, 1990, '活动支付奖励', '2025-12-10 00:24:07');
INSERT INTO `point_logs` VALUES (10, 2, 3, 1990, '活动支付奖励', '2025-12-10 01:02:19');
INSERT INTO `point_logs` VALUES (11, 2, 3, 1880, '活动支付奖励', '2025-12-10 01:17:04');
INSERT INTO `point_logs` VALUES (12, 2, 3, 1880, '活动支付奖励', '2025-12-10 01:25:44');

-- ----------------------------
-- Table structure for posts
-- ----------------------------
DROP TABLE IF EXISTS `posts`;
CREATE TABLE `posts`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '帖子主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `user_id` bigint NOT NULL COMMENT '发帖用户ID',
  `title` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '帖子标题',
  `topic_id` bigint NULL DEFAULT NULL COMMENT '关联话题ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '帖子正文',
  `images` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '图片列表(逗号分隔)',
  `is_repost` tinyint(1) NULL DEFAULT 0 COMMENT '是否为转发(0=原创, 1=转发)',
  `ref_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '转发类型(NEWS, ACTIVITY, LIVE)',
  `ref_id` bigint NULL DEFAULT NULL COMMENT '转发资源ID',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_posts_conf`(`conference_id` ASC) USING BTREE,
  INDEX `fk_posts_user`(`user_id` ASC) USING BTREE,
  INDEX `fk_posts_topic`(`topic_id` ASC) USING BTREE,
  CONSTRAINT `fk_posts_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_posts_topic` FOREIGN KEY (`topic_id`) REFERENCES `topics` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_posts_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '社区帖子表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of posts
-- ----------------------------
INSERT INTO `posts` VALUES (1, 1, 1, NULL, NULL, '第一条测试帖子', NULL, 0, NULL, NULL, '2025-12-09 10:00:00');
INSERT INTO `posts` VALUES (2, 1, 1, '欢迎来到西湖论剑', 1, '期待与大家在2025中国数谷·西湖论剑大会相见！', NULL, 0, NULL, NULL, '2025-12-09 10:05:00');
-- ----------------------------
-- Table structure for prizes
-- ----------------------------
DROP TABLE IF EXISTS `prizes`;
CREATE TABLE `prizes`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '奖品主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '奖品名称',
  `image_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '奖品图片URL',
  `value` int NULL DEFAULT 0 COMMENT '奖品价值',
  `stock` int NULL DEFAULT 0 COMMENT '库存',
  `probability` decimal(5, 4) NULL DEFAULT 0.0000 COMMENT '中奖概率',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_prize_conf`(`conference_id` ASC) USING BTREE,
  CONSTRAINT `fk_prize_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '奖品配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of prizes
-- ----------------------------
INSERT INTO `prizes` VALUES (1, 1, '西湖论剑定制双肩包', 'http://localhost:9000/xihu-conference/prizes/bag.png', 100, 50, 0.0000);
INSERT INTO `prizes` VALUES (2, 1, '定制棒球帽', 'http://localhost:9000/xihu-conference/prizes/hat.png', 60, 200, 0.0000);
INSERT INTO `prizes` VALUES (3, 1, '三合一数据线', 'http://localhost:9000/xihu-conference/prizes/line.png', 40, 1000, 0.0000);
INSERT INTO `prizes` VALUES (4, 1, '电子版研报合集', 'http://localhost:9000/xihu-conference/prizes/book.png', 20, 9999, 0.0000);

-- ----------------------------
-- Table structure for product_trials
-- ----------------------------
DROP TABLE IF EXISTS `product_trials`;
CREATE TABLE `product_trials`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '申请记录ID',
  `user_id` bigint NOT NULL COMMENT '申请用户ID',
  `product_id` bigint NOT NULL COMMENT '申请产品ID',
  `message` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '申请试用留言',
  `status` int NULL DEFAULT 0 COMMENT '审核状态(0=审核中, 1=通过)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_trial_user`(`user_id` ASC) USING BTREE,
  INDEX `fk_trial_prod`(`product_id` ASC) USING BTREE,
  CONSTRAINT `fk_trial_prod` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_trial_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '产品试用申请表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of product_trials
-- ----------------------------

-- ----------------------------
-- Table structure for products
-- ----------------------------
DROP TABLE IF EXISTS `products`;
CREATE TABLE `products`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '产品主键ID',
  `exhibitor_id` bigint NOT NULL COMMENT '所属展商ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '产品名称',
  `image_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '产品图片URL',
  `summary` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '产品简介(列表页展示)',
  `description` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '产品详情(富文本 HTML)',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_prod_exhib`(`exhibitor_id` ASC) USING BTREE,
  CONSTRAINT `fk_prod_exhib` FOREIGN KEY (`exhibitor_id`) REFERENCES `exhibitors` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 7 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '展商产品表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of products
-- ----------------------------
INSERT INTO `products` VALUES (1, 1, '恒脑·安全垂域大模型', 'http://localhost:9000/xihu-conference/products/hengnao.jpg', '业内首个安全垂直领域大模型，能够像人类安全专家一样思考，大幅提升安全运营效率。', '<p><strong>恒脑·安全垂域大模型</strong> 是安恒信息基于大模型技术研发的安全辅助决策系统。</p><p>核心能力包括：</p><ul><li>智能辅助研判：自动分析告警，准确率高达98%。</li><li>自然语言交互：支持通过对话查询威胁情报。</li><li>自动化处置：通过编排剧本自动响应安全事件。</li></ul><p><img src=\"http://localhost:9000/xihu-conference/details/hengnao_intro.jpg\" style=\"width:100%;\" /></p>');
INSERT INTO `products` VALUES (2, 1, 'MSS安全托管服务', 'http://localhost:9000/xihu-conference/products/bangong.png', '7*24小时全天候安全托管，人机共智，让安全建设更省心、更高效。', '<p>MSS安全托管服务通过<strong>“人+流程+平台”</strong>的模式，为用户提供全生命周期的安全保障。</p><h3>服务优势：</h3><p>1. <strong>降本增效</strong>：无需组建庞大的安全团队。<br>2. <strong>专家值守</strong>：安恒云端安服专家7*24小时在线。<br>3. <strong>快速响应</strong>：分钟级威胁发现与处置。</p>');
INSERT INTO `products` VALUES (3, 1, 'AiSort数据安全标签系统', 'http://localhost:9000/xihu-conference/products/bangongzhidun.png', '利用AI技术对海量数据进行自动化分类分级，解决数据资产梳理难题。', '<p>AiSort 系统采用机器学习与自然语言处理技术，实现数据资产的<strong>自动化发现</strong>与<strong>智能化打标</strong>。</p><p>适用于金融、政务、医疗等数据密集型行业，帮助客户满足《数据安全法》合规要求。</p>');

-- ----------------------------
-- Table structure for sys_conferences
-- ----------------------------
DROP TABLE IF EXISTS `sys_conferences`;
CREATE TABLE `sys_conferences`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `year` int NOT NULL COMMENT '大会年份(如:2025)',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '大会全称',
  `theme` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '年度主题',
  `poster_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '大会海报URL',
  `promo_video_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '大会宣传视频URL',
  `domain_key` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '域名标识(如:2025)',
  `start_date` date NULL DEFAULT NULL COMMENT '开始日期',
  `end_date` date NULL DEFAULT NULL COMMENT '结束日期',
  `status` int NULL DEFAULT 0 COMMENT '状态(0=筹备, 1=进行, 2=归档)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '大会届次主表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of sys_conferences
-- ----------------------------
INSERT INTO `sys_conferences` VALUES (1, 2025, '2025中国数谷·西湖论剑大会', '数智无界，安全共生', 'http://localhost:9000/xihu-conference/conference/images/conference-2025.png', 'http://localhost:9000/xihu-conference/conference/videos/conference-2025.mp4', '2025', '2025-05-09', '2025-05-11', 1, '2025-11-26 10:32:02');

-- ----------------------------
-- Table structure for topics
-- ----------------------------
DROP TABLE IF EXISTS `topics`;
CREATE TABLE `topics`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '话题主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `title` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '话题名称(带#)',
  `view_count` int NULL DEFAULT 0 COMMENT '热度值',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_topics_conf`(`conference_id` ASC) USING BTREE,
  CONSTRAINT `fk_topics_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '社区话题表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of topics
-- ----------------------------
INSERT INTO `topics` VALUES (1, 1, '#西湖论剑2025', 5000);
INSERT INTO `topics` VALUES (2, 1, '#AI安全', 3200);
INSERT INTO `topics` VALUES (3, 1, '#我在现场', 1500);

-- ----------------------------
-- Table structure for user_agenda_subscriptions
-- ----------------------------
DROP TABLE IF EXISTS `user_agenda_subscriptions`;
CREATE TABLE `user_agenda_subscriptions`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '订阅主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `agenda_id` bigint NOT NULL COMMENT '议程ID',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '订阅时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_sub_user`(`user_id` ASC) USING BTREE,
  INDEX `fk_sub_agenda`(`agenda_id` ASC) USING BTREE,
  CONSTRAINT `fk_sub_agenda` FOREIGN KEY (`agenda_id`) REFERENCES `conference_agendas` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_sub_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户日程订阅表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user_agenda_subscriptions
-- ----------------------------
INSERT INTO `user_agenda_subscriptions` VALUES (1, 1, 1, '2025-11-26 10:33:26');
INSERT INTO `user_agenda_subscriptions` VALUES (2, 1, 2, '2025-11-26 10:33:26');

-- ----------------------------
-- Table structure for users
-- ----------------------------
DROP TABLE IF EXISTS `users`;
CREATE TABLE `users`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
  `openid` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '微信OpenID',
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '密码(加密存储,小程序用户可为空)',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '昵称',
  `avatar_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '手机号',
  `real_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '真实姓名',
  `company` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '公司名称',
  `department` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '部门名称',
  `position` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '职位',
  `email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '邮箱地址',
  `face_img_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '人脸识别基准照(用于线下刷脸签到)',
  `role_type` tinyint NOT NULL DEFAULT 1 COMMENT '角色类型(0=管理员, 1=用户, 2=展商)',
  `points_balance` int NULL DEFAULT 0 COMMENT '积分余额',
  `status` tinyint NULL DEFAULT 1 COMMENT '状态(0=禁用, 1=正常, 2=冻结)',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `shipping_address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '收货地址',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_openid`(`openid` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of users
-- ----------------------------
INSERT INTO `users` VALUES (1, 'oZx1234567890', '123', '暴躁且无脑666', 'http://localhost:9000/xihu-conference/users/avatars/user_1.jpg', '17306421523', '张三', '杭州某某科技有限公司', '研发部', '高级工程师', 'zhangsan@example.com', NULL, 1, 100, 1, '2025-11-26 10:33:26', NULL);
INSERT INTO `users` VALUES (2, 'phone_15656565656', 'e10adc3949ba59abbe56e057f20f883e', '123', 'http://localhost:9000/xihu-conference/users/avatars/____E-R_.drawio.png', '15656565656', '嘻嘻嘻', '', '', '', '', NULL, 1, 14410, 1, NULL, NULL);
INSERT INTO `users` VALUES (3, 'phone_18888888867', 'e10adc3949ba59abbe56e057f20f883e', '123456', 'http://localhost:9000/xihu-conference/users/avatars/________2_.png', '18888888867', NULL, NULL, NULL, NULL, NULL, NULL, 1, 0, 1, NULL, NULL);
INSERT INTO `users` VALUES (4, 'phone_17777777777', 'e10adc3949ba59abbe56e057f20f883e', '1234567', 'http://localhost:9000/xihu-conference/users/avatars/conference-2022.png', '17777777777', NULL, NULL, NULL, NULL, NULL, NULL, 1, 0, 1, NULL, NULL);

-- ----------------------------
-- Table structure for venues
-- ----------------------------
DROP TABLE IF EXISTS `venues`;
CREATE TABLE `venues`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `conference_id` bigint NOT NULL COMMENT '所属大会ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '场馆名称(如:中国数谷大厦)',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '详细地址',
  `image_urls` json NULL COMMENT '图片列表，存JSON数组 [\"url1\", \"url2\"]',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '场馆硬件简介',
  `create_time` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `fk_venues_conf`(`conference_id` ASC) USING BTREE,
  CONSTRAINT `fk_venues_conf` FOREIGN KEY (`conference_id`) REFERENCES `sys_conferences` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '大会场馆表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of venues
-- ----------------------------
INSERT INTO `venues` VALUES (1, 1, '中国数谷大厦', '杭州市滨江区建业路与滨兴路交叉口', '[\"http://localhost:9000/xihu-conference/venues/shugu_ building_image1.png\", \"http://localhost:9000/xihu-conference/venues/shugu_ building_image2.png\"]', '大会主会场，承办开幕式及主论坛', '2025-11-26 10:32:02');
INSERT INTO `venues` VALUES (2, 1, '安恒大厦', '杭州市滨江区西兴街道联慧街188号', '[\"http://localhost:9000/xihu-conference/venues/anheng_ building_image1.jpg\", \"http://localhost:9000/xihu-conference/venues/anheng_ building_image2.jpg\"]', '大会分会场，承办新品发布会及部分研讨会', '2025-11-26 10:32:02');

-- ----------------------------
-- Table structure for notification
-- ----------------------------
DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  `user_id` bigint NOT NULL COMMENT '接收通知的用户ID',
  `from_user_id` bigint NOT NULL COMMENT '触发通知的用户ID',
  `type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '通知类型：POST_LIKE(帖子点赞), COMMENT_LIKE(评论点赞), POST_COMMENT(帖子评论), COMMENT_REPLY(评论回复)',
  `post_id` bigint NULL DEFAULT NULL COMMENT '关联的帖子ID（兼容字段）',
  `target_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '目标类型：POST(帖子)/ACTIVITY(活动)',
  `target_id` bigint NULL DEFAULT NULL COMMENT '目标ID：帖子ID或活动ID',
  `comment_id` bigint NULL DEFAULT NULL COMMENT '关联的评论ID',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '评论内容（用于显示）',
  `is_read` tinyint NOT NULL DEFAULT 0 COMMENT '是否已读：0未读，1已读',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_create_time`(`create_time` ASC) USING BTREE,
  INDEX `idx_is_read`(`is_read` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '消息通知表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of notification
-- ----------------------------

SET FOREIGN_KEY_CHECKS = 1;
