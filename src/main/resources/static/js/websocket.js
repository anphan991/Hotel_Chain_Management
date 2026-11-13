/**
 * WebSocket Realtime Client (SockJS + STOMP)
 * Phục vụ: Cập nhật sơ đồ phòng realtime, thông báo đặt phòng mới, buồng phòng
 */
const HotelWebSocket = (function () {
    let stompClient = null;

    function connect(onConnected, onError) {
        if (typeof SockJS === 'undefined' || typeof Stomp === 'undefined') {
            console.warn('SockJS hoặc Stomp chưa được nạp.');
            return;
        }

        const socket = new SockJS('/ws');
        stompClient = Stomp.over(socket);
        stompClient.debug = null; // Tắt log debug chi tiết trong console

        stompClient.connect({}, function (frame) {
            console.log('Connected to Hotel Realtime WebSocket: ' + frame);
            if (typeof onConnected === 'function') {
                onConnected(stompClient);
            }
        }, function (error) {
            console.error('Lỗi kết nối WebSocket: ', error);
            if (typeof onError === 'function') {
                onError(error);
            }
        });
    }

    function subscribeRoomStatus(branchId, callback) {
        if (!stompClient) return null;
        return stompClient.subscribe('/topic/branch/' + branchId + '/rooms', function (message) {
            const data = JSON.parse(message.body);
            if (typeof callback === 'function') {
                callback(data);
            }
        });
    }

    function disconnect() {
        if (stompClient !== null) {
            stompClient.disconnect();
            console.log('Disconnected WebSocket.');
        }
    }

    return {
        connect: connect,
        subscribeRoomStatus: subscribeRoomStatus,
        disconnect: disconnect,
        getClient: function () { return stompClient; }
    };
})();
