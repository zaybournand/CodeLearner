import ws from 'k6/ws';
import http from 'k6/http';
import { BASE_URL, login } from './auth.js';
import { check } from 'k6';

export const options = {
  stages: [
    { duration: '15s', target: 200 },
    { duration: '30s', target: 1000 },
    { duration: '20s', target: 1000 },
    { duration: '10s', target: 0 },
  ],
};

export default function () {
  const WS_URL = BASE_URL.replace(/^http/, 'ws') + '/ws/websocket';
  const loginRes = login();
  check(loginRes, { 'logged in successfully': (r) => r.status === 200 });

  const wsParams = {
    headers: {
      'Cookie': Object.entries(http.cookieJar().cookiesForURL(BASE_URL)).flatMap(([name, values]) => values.map(value => `${name}=${value}`)).join('; '),
      'Origin': __ENV.FRONTEND_ORIGIN || 'http://localhost:3000'
    }
  };

  const res = ws.connect(WS_URL, wsParams, function (socket) {


    socket.on('open', function () {
      socket.send("CONNECT\naccept-version:1.1,1.0\n\n\0");
    });


    socket.on('message', function (msg) {


      if (msg.includes('CONNECTED')) {

        const subscribeFrame = "SUBSCRIBE\nid:sub-0\ndestination:/topic/messages.react\n\n\0";
        socket.send(subscribeFrame);


        const chatPayload = JSON.stringify({
          message: 'Hello from k6 load test!'
        });

        const sendFrame = `SEND\ndestination:/app/sendMessage/react\ncontent-type:application/json\n\n${chatPayload}\0`;
        socket.send(sendFrame);
      }
    });

    socket.setTimeout(function () {
      socket.close();
    }, 10000);
  });

  check(res, { 'websocket upgraded successfully': (r) => r && r.status === 101 });
}
