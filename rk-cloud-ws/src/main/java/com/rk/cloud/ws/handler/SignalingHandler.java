package com.rk.cloud.ws.handler;

import com.rk.cloud.ws.util.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class SignalingHandler extends TextWebSocketHandler {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    
    // 房间管理: roomId -> Map<sessionId, session>
    private final Map<String, Map<String, WebSocketSession>> rooms = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) {
        sessions.put(session.getId(), session);
        log.info("新设备连接，ID: {}", session.getId());
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, @NonNull TextMessage message) throws Exception {
        String payload = message.getPayload();
        Map<String, Object> jsonMsg = JsonUtils.toMap(payload);
        String type = (String) jsonMsg.get("type");
        
        // 处理加入房间请求
        if ("join".equals(type)) {
            String roomId = (String) jsonMsg.get("roomId");
            if (roomId != null && !roomId.isEmpty()) {
                joinRoom(roomId, session);
                log.info("会话 {} 加入房间 {}", session.getId(), roomId);
                
                // 发送确认消息
                Map<String, Object> confirmMsg = new ConcurrentHashMap<>();
                confirmMsg.put("type", "joined");
                confirmMsg.put("roomId", roomId);
                confirmMsg.put("sessionId", session.getId());
                session.sendMessage(new TextMessage(JsonUtils.toJson(confirmMsg)));
            }
            return;
        }
        
        // 处理离开房间请求
        if ("leave".equals(type)) {
            String roomId = (String) jsonMsg.get("roomId");
            if (roomId != null && !roomId.isEmpty()) {
                leaveRoom(roomId, session);
                log.info("会话 {} 离开房间 {}", session.getId(), roomId);
            }
            return;
        }
        
        log.info("收到消息类型: {}, 转发给房间内其他设备", type);

        // 获取消息中的房间ID
        String roomId = (String) jsonMsg.get("roomId");
        
        if (roomId != null && !roomId.isEmpty()) {
            // 转发给同一房间内的其他会话
            forwardToRoom(roomId, session, payload);
        } else {
            // 如果没有指定房间ID，广播给所有其他会话（兼容旧版本）
            broadcastExcept(session, payload);
        }
    }

    @Override
    public void afterConnectionClosed(@NonNull WebSocketSession session, @NonNull CloseStatus status) {
        sessions.remove(session.getId());
        
        // 从所有房间中移除该会话
        for (Map.Entry<String, Map<String, WebSocketSession>> entry : rooms.entrySet()) {
            String roomId = entry.getKey();
            Map<String, WebSocketSession> roomSessions = entry.getValue();
            roomSessions.remove(session.getId());
            
            // 如果房间为空，删除房间
            if (roomSessions.isEmpty()) {
                rooms.remove(roomId);
                log.info("房间 {} 已删除（无会话）", roomId);
            }
        }
        
        log.info("设备断开连接, ID: {}", session.getId());
    }
    
    /**
     * 加入房间
     */
    private void joinRoom(String roomId, WebSocketSession session) {
        rooms.computeIfAbsent(roomId, k -> new ConcurrentHashMap<>());
        rooms.get(roomId).put(session.getId(), session);
        log.info("房间 {} 当前有 {} 个会话", roomId, rooms.get(roomId).size());
    }
    
    /**
     * 离开房间
     */
    private void leaveRoom(String roomId, WebSocketSession session) {
        Map<String, WebSocketSession> roomSessions = rooms.get(roomId);
        if (roomSessions != null) {
            roomSessions.remove(session.getId());
            
            // 通知房间内其他会话
            Map<String, Object> leaveMsg = new ConcurrentHashMap<>();
            leaveMsg.put("type", "peerLeft");
            leaveMsg.put("sessionId", session.getId());
            leaveMsg.put("roomId", roomId);
            
            try {
                for (WebSocketSession targetSession : roomSessions.values()) {
                    if (targetSession.isOpen()) {
                        targetSession.sendMessage(new TextMessage(JsonUtils.toJson(leaveMsg)));
                    }
                }
            } catch (Exception e) {
                log.error("发送离开消息失败", e);
            }
            
            // 如果房间为空，删除房间
            if (roomSessions.isEmpty()) {
                rooms.remove(roomId);
            }
        }
    }
    
    /**
     * 转发消息到房间内其他会话
     */
    private void forwardToRoom(String roomId, WebSocketSession fromSession, String message) {
        Map<String, WebSocketSession> roomSessions = rooms.get(roomId);
        if (roomSessions == null || roomSessions.isEmpty()) {
            log.warn("房间 {} 不存在或为空", roomId);
            return;
        }
        
        int sentCount = 0;
        for (Map.Entry<String, WebSocketSession> entry : roomSessions.entrySet()) {
            String sessionId = entry.getKey();
            WebSocketSession targetSession = entry.getValue();
            
            // 不发送给发送者自己
            if (!sessionId.equals(fromSession.getId()) && targetSession.isOpen()) {
                try {
                    targetSession.sendMessage(new TextMessage(message));
                    sentCount++;
                } catch (Exception e) {
                    log.error("发送消息到会话 {} 失败", sessionId, e);
                }
            }
        }
        
        log.debug("消息已转发到房间 {} 的 {} 个会话", roomId, sentCount);
    }
    
    /**
     * 广播给除了自己以外的所有会话（兼容旧版本）
     */
    private void broadcastExcept(WebSocketSession fromSession, String message) {
        for (WebSocketSession targetSession : sessions.values()) {
            if (!targetSession.getId().equals(fromSession.getId()) && targetSession.isOpen()) {
                try {
                    targetSession.sendMessage(new TextMessage(message));
                } catch (Exception e) {
                    log.error("广播消息失败", e);
                }
            }
        }
    }

}