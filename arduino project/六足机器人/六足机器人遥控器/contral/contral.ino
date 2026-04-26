#include <SPI.h>
#include <nRF24L01.h>
#include <RF24.h>

const uint64_t pipeOut = 0xE9E8F0F0E1LL;
RF24 radio(7, 8);

// 修改结构体以适配接收端
struct Signal {
  byte L_up_down; // 上为0，下为255
  byte R_up_down; // 上为0，下为255
  byte L_left_right; // 左为255，右为0
  byte R_left_right; // 左为255，右为0
  byte L_b; // 遥感2开关状态，0为按下
  byte R_b; // 遥感1开关状态，0为按下
};

Signal data;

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
  // 1. 初始化nRF24L01无线模块
    radio.begin();
    radio.openWritingPipe(pipeOut); // 打开发送管道
    radio.stopListening(); // 设为“发送模式”（接收端用startListening()）
    ResetData(); 

  // 2. 初始化串口（用于打印调试数据，波特率9600）
    Serial.begin(9600);
    ResetData();
  // 3. 设置摇杆按键引脚为上拉输入（INPUT_PULLUP：未按下时为高电平1，按下为低电平0）
    pinMode(A5, INPUT_PULLUP); // 设置A7和A4引脚模式为INPUT_PULLUP
    pinMode(A4, INPUT_PULLUP);
}


// 摇杆模拟值映射函数：将ADC值（0-1023）映射到0-255，并支持反向
int mapJoystickValues(int val, int lower, int middle, int upper, bool reverse)
{
    val = constrain(val, lower, upper);// 限制值在[lower, upper]范围内，防止超出
    if ( val < middle )
        val = map(val, lower, middle, 0, 128);// 下区间映射到0-127
    else
        val = map(val, middle, upper, 128, 255); // 上区间映射到128-255
    return ( reverse ? 255 - val : val ); // 反向时翻转值（如“上=0，下=255”）
}

void loop()
{
    delay(10);// 控制发送频率（100ms一次，避免数据拥堵）

    // 1. 读取左摇杆（A0=上下，A1=左右）并映射
    data.L_up_down = mapJoystickValues( analogRead(A0), 12, 524, 1015, true ); // 调整映射以适配接收端的结构体
    data.L_left_right = mapJoystickValues( analogRead(A1), 12, 524, 1020, true );
    // 2. 读取右摇杆（A2=上下，A3=左右）并映射
    data.R_up_down = mapJoystickValues( analogRead(A2), 12, 524, 1020, true );    
    data.R_left_right = mapJoystickValues( analogRead(A3), 12, 524, 1020, true );

    // 3. 读取摇杆按键状态（INPUT_PULLUP：按下为0，未按下为1）
    data.L_b = digitalRead(A5); // 读取遥感开关状态
    data.R_b = digitalRead(A4);

    // Serial.print(analogRead(A0)); Serial.print(",");Serial.print(analogRead(A1));Serial.print(",");
    // Serial.print(analogRead(A2));Serial.print(","); Serial.println(analogRead(A3));
  
    // 4. 串口打印调试数据（格式清晰，避免重复）
    Serial.print("左摇杆：上下="); Serial.print(data.L_up_down);
    Serial.print("，左右="); Serial.print(data.L_left_right);
    Serial.print("，按键="); Serial.print(data.L_b);
  
    Serial.print(" | 右摇杆：上下="); Serial.print(data.R_up_down);
    Serial.print("，左右="); Serial.print(data.R_left_right);
    Serial.print("，按键="); Serial.println(data.R_b); // println换行


    radio.write(&data, sizeof(Signal));
}    