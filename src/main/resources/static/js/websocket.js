/**
 * WebSocket Realtime Client (SockJS + STOMP)
 * Phục vụ: Cập nhật sơ đồ phòng realtime, thông báo đặt phòng mới, buồng phòng
 */
const HotelWebSocket = (function () {
    let stompClient = null;
    let isConnecting = false;
    let pendingOnConnect = [];
    let pendingOnError = [];

    function connect(onConnected, onError) {
        if (typeof SockJS === 'undefined' || typeof Stomp === 'undefined') {
            console.warn('SockJS hoặc Stomp chưa được nạp.');
            return;
        }

        if (stompClient && stompClient.connected) {
            if (typeof onConnected === 'function') {
                onConnected(stompClient);
            }
            return;
        }

        if (typeof onConnected === 'function') {
            pendingOnConnect.push(onConnected);
        }
        if (typeof onError === 'function') {
            pendingOnError.push(onError);
        }

        if (isConnecting) {
            return;
        }
        isConnecting = true;

        const socket = new SockJS('/ws');
        stompClient = Stomp.over(socket);
        stompClient.debug = null; // Tắt log debug chi tiết trong console

        stompClient.connect({}, function (frame) {
            isConnecting = false;
            console.log('Connected to Hotel Realtime WebSocket: ' + frame);
            const callbacks = pendingOnConnect.slice();
            pendingOnConnect = [];
            pendingOnError = [];
            callbacks.forEach(function (cb) {
                try { cb(stompClient); } catch (e) { console.error(e); }
            });
        }, function (error) {
            isConnecting = false;
            console.error('Lỗi kết nối WebSocket: ', error);
            const errorCallbacks = pendingOnError.slice();
            pendingOnConnect = [];
            pendingOnError = [];
            errorCallbacks.forEach(function (cb) {
                try { cb(error); } catch (e) { console.error(e); }
            });
        });
    }

    function subscribeRoomStatus(branchId, callback) {
        if (!stompClient || !stompClient.connected) return null;
        return stompClient.subscribe('/topic/branch/' + branchId + '/rooms', function (message) {
            const data = JSON.parse(message.body);
            if (typeof callback === 'function') {
                callback(data);
            }
        });
    }

    function subscribeUserNotifications(callback) {
        if (!stompClient || !stompClient.connected) return null;
        return stompClient.subscribe('/user/queue/notifications', function (message) {
            try {
                const data = JSON.parse(message.body);
                if (typeof callback === 'function') {
                    callback(data);
                }
            } catch (e) {
                console.warn('Không thể phân tích thông báo WebSocket cá nhân:', e);
            }
        });
    }

    function disconnect() {
        isConnecting = false;
        pendingOnConnect = [];
        pendingOnError = [];
        if (stompClient !== null) {
            stompClient.disconnect();
            stompClient = null;
            console.log('Disconnected WebSocket.');
        }
    }

    return {
        connect: connect,
        subscribeRoomStatus: subscribeRoomStatus,
        subscribeUserNotifications: subscribeUserNotifications,
        disconnect: disconnect,
        getClient: function () { return stompClient; }
    };
})();
