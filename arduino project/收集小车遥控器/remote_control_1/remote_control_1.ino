#include <SPI.h>
#include <nRF24L01.h>
#include <RF24.h>

const uint64_t pipeOut = 0xE9E8F0F0E2LL;
RF24 radio(7, 8);

// 修改结构体以适配接收端
struct Signal {
  byte L_up_down; // 上为0，下为255
  byte R_up_down; // 上为0，下为255
  byte L_left_right; // 左为255，右为0
  byte R_left_right; // 左为255，右为0
  byte R_b; // 遥感1开关状态，0为按下
};

Signal data;

void ResetData() 
{
    data.L_up_down = 127;
    data.R_up_down = 127;
    data.L_left_right = 127;
    data.R_left_right = 127;
    data.R_b = 1; // 初始化为未按下状态
}

void setup()
{
    radio.begin();
    radio.openWritingPipe(pipeOut);
    radio.stopListening();
    ResetData();

    // 设置A7和A4引脚模式为INPUT_PULLUP
    pinMode(A7, INPUT_PULLUP);
    pinMode(A4, INPUT_PULLUP);
}

int mapJoystickValues(int val, int lower, int middle, int upper, bool reverse)
{
    val = constrain(val, lower, upper);
    if ( val < middle )
        val = map(val, lower, middle, 0, 128);
    else
        val = map(val, middle, upper, 128, 255);
    return ( reverse ? 255 - val : val );
}

void loop()
{
    delay(100);

    // 调整映射以适配接收端的结构体
    data.L_up_down = mapJoystickValues( analogRead(A0), 12, 524, 1015, true );
    data.L_left_right = mapJoystickValues( analogRead(A1), 12, 524, 1020, true );      
    data.R_up_down = mapJoystickValues( analogRead(A2), 12, 524, 1020, true );    
    data.R_left_right = mapJoystickValues( analogRead(A3), 12, 524, 1020, true );

    // 读取遥感开关状态
    data.R_b = digitalRead(A4);

    radio.write(&data, sizeof(Signal));
}    