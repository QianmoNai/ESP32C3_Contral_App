#include <SPI.h>
#include <nRF24L01.h>
#include <RF24.h>
#include <Servo.h>

int ch_width_1 = 0;
int ch_width_2 = 0;
int ch_width_3 = 0;
int ch_width_4 = 0;

Servo ch1;
Servo ch2;
Servo ch3;
Servo ch4;

struct Signal {
  byte L_up_down;//上为0，下为255
  byte R_up_down;//上为0，下为255
  byte L_left_right;//左为255，右为0
  byte R_left_right;//左为255，右为0
  byte R_b; // 遥感1开关状态，0为按下
};

Signal data;
const uint64_t pipeIn = 0xE9E8F0F0E1LL;
RF24 radio(7, 8);

bool newDataReceived = false; // 新增标志位

void ResetData()
{
    data.L_up_down = 127;
    data.R_up_down = 127;
    data.L_left_right = 127;
    data.R_left_right = 127;
    data.R_b = 1; // 初始化开关状态
}
void setup()
{
    Serial.begin(9600); // 初始化串口通信，波特率为9600
    ch1.attach(2);
    ch2.attach(3);
    ch3.attach(4);
    ch4.attach(5);
    ResetData();
    radio.begin();
    radio.openReadingPipe(1, pipeIn);

    radio.startListening();
}
unsigned long lastRecvTime = 0;
void recvData()
{
    while (radio.available()) {
        radio.read(&data, sizeof(Signal));
        lastRecvTime = millis();
        newDataReceived = true; // 接收到新数据，设置标志位
    }
}
void loop()
{
    recvData();
    unsigned long now = millis();
    if (now - lastRecvTime > 1000) {
        ResetData();
    }
    ch_width_1 = map(data.L_up_down, 0, 255, 1000, 2000);
    ch_width_2 = map(data.R_up_down, 0, 255, 1000, 2000);
    ch_width_3 = map(data.L_left_right, 0, 255, 1000, 2000);
    ch_width_4 = map(data.R_left_right, 0, 255, 1000, 2000);
    ch1.writeMicroseconds(ch_width_1);
    ch2.writeMicroseconds(ch_width_2);
    ch3.writeMicroseconds(ch_width_3);
    ch4.writeMicroseconds(ch_width_4);

    if (newDataReceived) {
        // 将接收到的数据发送到串口监视器
        Serial.print("L_up_down: ");
        Serial.print(data.L_up_down);
        Serial.print(", R_up_down: ");
        Serial.print(data.R_up_down);
        Serial.print(", L_left_right: ");
        Serial.print(data.L_left_right);
        Serial.print(", R_left_right: ");
        Serial.print(data.R_left_right);
        Serial.print(", R_b: ");
        Serial.print(data.R_b);
        Serial.println();
        newDataReceived = false; // 发送完数据后，重置标志位
    }
}    