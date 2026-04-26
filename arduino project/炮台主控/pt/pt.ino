#include <SPI.h>
#include <nRF24L01.h>
#include <RF24.h>

// 定义两个PWM引脚
const int pwmPin1 = 9;
const int pwmPin2 = 10;
const int pwmPin3 = 6;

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
byte PWM_value = 255; // 新增变量PWM_value，范围0到255
bool timeoutFlag = false; // 新增超时标志位
bool tt_moter_flag = false; // 滚轮的转动标志位

//改变和设置pwm的值
void set_pwm_out()
{
  // 输出固定的PWM占空比
  analogWrite(pwmPin1, PWM_value);
  analogWrite(pwmPin2, PWM_value);
}
void change_pwm_number()
{
    // 根据L_up_down的值更新A的值
    if (data.L_up_down == 255) {
        if (PWM_value <= 250) { // 避免溢出
            PWM_value += 5;
            set_pwm_out();
        }
    } else if (data.L_up_down == 0) {
        if (PWM_value >= 5) { // 避免溢出
            PWM_value -= 5;
            set_pwm_out();
        }
    }
    if(data.R_b==0)
    {
        digitalWrite(pwmPin3, HIGH);
    }
    else
    {
        digitalWrite(pwmPin3, LOW);
    }
    
}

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
    // 输出固定的PWM占空比
    analogWrite(pwmPin1, 255);
    analogWrite(pwmPin2, 255);
    //analogWrite(pwmPin3, 100);
    digitalWrite(pwmPin3, LOW);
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

    if (timeoutFlag) {
        PWM_value = 255;
        set_pwm_out();
        digitalWrite(pwmPin3, LOW);
        timeoutFlag = false; // 处理完超时情况，重置标志位
    }

    if (count == 10000) {
        change_pwm_number();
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
        Serial.print(", PWM_value: ");
        Serial.print(PWM_value);
        Serial.println();
        newDataReceived = false; // 发送完数据后，重置标志位
    }
}    