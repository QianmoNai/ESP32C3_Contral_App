#include <SPI.h>
#include <nRF24L01.h>
#include <RF24.h>

const int laser_controlPin = 2;//激光控制的引脚

struct Signal {
  byte L_up_down; // 上为0，下为255
  byte R_up_down; // 上为0，下为255
  byte L_left_right; // 左为255，右为0
  byte R_left_right; // 左为255，右为0
  byte L_b; // 遥感2开关状态，0为按下
  byte R_b; // 遥感1开关状态，0为按下
};

unsigned int count = 0;

Signal data;
const uint64_t pipeIn = 0xE9E8F0F0E1LL;
RF24 radio(7, 8);

bool currentState = LOW;bool change_pin_flag=false;//电平反转标志位

bool newDataReceived = false; // 新增标志位
bool timeoutFlag = false; // 新增超时标志位
bool tt_moter_flag = false; // 滚轮的转动标志位
bool A0_flag=true;

//初始化结构体
void ResetData() 
{
    data.L_up_down = 127;
    data.R_up_down = 127;
    data.L_left_right = 127;
    data.R_left_right = 127;
    data.L_b = 1; // 初始化为未按下状态
    data.R_b = 1; // 初始化为未按下状态
}


void setup()
{
    Serial.begin(115200); // 初始化串口通信，波特率为115200
    pinMode(laser_controlPin, OUTPUT); // 将激光控制引脚设置为输出模式
    digitalWrite(laser_controlPin, LOW);
    //初始化接收模块
    ResetData();
    radio.begin();
    radio.openReadingPipe(1, pipeIn);
    radio.startListening();
}



unsigned long lastRecvTime = 0;

void recvData()
{
  if (radio.available()) {
      radio.read(&data, sizeof(Signal));
      lastRecvTime = millis();
      newDataReceived = true; // 接收到新数据，设置标志位
      timeoutFlag = false; // 接收到新数据，重置超时标志位
  }
}

void recvUARTData_contral()
{
  if (Serial.available() > 0) {
    char receivedChar = Serial.read(); // 读取1字节数据
    if(receivedChar==0x01)
    {
      digitalWrite(laser_controlPin, HIGH);
    }
    else if(receivedChar==0x00)
    {
      digitalWrite(laser_controlPin, LOW);
    }
  }
}

void loop()
{
    count++;
    recvData();
    recvUARTData_contral();
    unsigned long now = millis();
    if (now - lastRecvTime > 1000) {
        ResetData();
        timeoutFlag = true; // 超过一秒未收到数据，设置超时标志位
    }

    if (timeoutFlag) {
      Serial.write(0xA0);
      timeoutFlag = false; // 处理完超时情况，重置标志位
    }

    if (count == 10000) {
        count = 0;
    }


    if (newDataReceived) {

      //用于测试接收数据
      //test_getdata_print()

      if(data.R_b==0)
      {
        if(change_pin_flag==false)
        {
          currentState = !currentState;
          digitalWrite(laser_controlPin, currentState);
          change_pin_flag=true;
        }
      }
      else
      {change_pin_flag=false;}

      if(data.L_b==0)
      {Serial.write(0xAA);A0_flag=true;}
      else if(data.L_up_down==0)
      {Serial.write(0xA1);A0_flag=true;}
      else if(data.L_up_down==255)
      {Serial.write(0xA2);A0_flag=true;}
      else if(data.L_left_right==255)
      {Serial.write(0xA3);A0_flag=true;}
      else if(data.L_left_right==0)
      {Serial.write(0xA4);A0_flag=true;}
      else if(data.R_up_down==0)
      {Serial.write(0xA5);A0_flag=true;}
      else if(data.R_up_down==255)
      {Serial.write(0xA6);A0_flag=true;}
      else if(data.R_left_right==255)
      {Serial.write(0xA7);A0_flag=true;}
      else if(data.R_left_right==0)
      {Serial.write(0xA8);A0_flag=true;}
      else if(A0_flag)
      {Serial.write(0xA9);A0_flag=false;}


      newDataReceived = false; // 发送完数据后，重置标志位
    }
}    


void test_getdata_print()
{
  // 将接收到的数据发送到串口监视器
  Serial.print("L_up_down: ");
  Serial.print(data.L_up_down);
  Serial.print(", R_up_down: ");
  Serial.print(data.R_up_down);
  Serial.print(", L_left_right: ");
  Serial.print(data.L_left_right);
  Serial.print(", R_left_right: ");
  Serial.print(data.R_left_right);
  Serial.print(", L_b: ");
  Serial.print(data.L_b);
  Serial.print(", R_b: ");
  Serial.print(data.R_b);

  Serial.println();

}