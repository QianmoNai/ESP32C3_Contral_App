#include <SPI.h>
#include <nRF24L01.h>
#include <RF24.h>

// 定义两个PWM引脚
const int pwmPin1 = 9;const int pwmPin2 = 10;const int pwmPin3 = 6;

const int INA_1= 14;const int INB_1= 15;const int INA_2= 16;const int INB_2= 17;
const int INA_3= 9;const int INB_3= 10;const int INA_4= 9;const int INB_4= 10;



struct Signal {
  byte L_up_down;//上为0，下为255
  byte R_up_down;//上为0，下为255
  byte L_left_right;//左为255，右为0
  byte R_left_right;//左为255，右为0
  byte R_b; // 遥感1开关状态，0为按下
};

unsigned int count = 0;

Signal data;
const uint64_t pipeIn = 0xE9E8F0F0E1LL;
RF24 radio(7, 8);

bool newDataReceived = false; // 新增标志位
bool timeoutFlag = false; // 新增超时标志位
bool tt_moter_flag = false; // 滚轮的转动标志位


//初始化结构体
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
    // 将引脚设置为输出模式
    pinMode(pwmPin1, OUTPUT);
    pinMode(pwmPin2, OUTPUT);
    pinMode(pwmPin3, OUTPUT);
    //初始化接收模块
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
        timeoutFlag = false; // 接收到新数据，重置超时标志位
    }
}

void loop()
{
    count++;
    recvData();
    unsigned long now = millis();
    if (now - lastRecvTime > 1000) {
        ResetData();
        timeoutFlag = true; // 超过一秒未收到数据，设置超时标志位
    }
    //超时部分处理
    if (timeoutFlag) {
        digitalWrite(pwmPin3, LOW);
        timeoutFlag = false; // 处理完超时情况，重置标志位
    }
    //定时处理部分
    if (count == 10000) {
        count = 0;
    }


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